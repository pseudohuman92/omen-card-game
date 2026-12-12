package com.visitor.server;

import com.visitor.protocol.Types;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * Authoritative registry for ephemeral private match lobbies, short room codes, active private
 * match room-code mappings, and private draft settings ({@code OMEN-SOCIAL-001}).
 *
 * <p>Room codes are 6 uppercase unambiguous alphanumeric characters (excluding {@code O/0/I/1})
 * checked for collisions against both waiting lobbies and live matches. Waiting lobbies expire
 * after a bounded idle TTL and never touch public matchmaking queues.
 */
public final class PrivateLobbyManager {

    /** 32-symbol unambiguous alphabet excluding O, 0, I, 1. */
    public static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    public static final int ROOM_CODE_LENGTH = 6;
    public static final long DEFAULT_LOBBY_TTL_MILLIS = 15L * 60L * 1000L;
    private static final int MAX_GENERATION_ATTEMPTS = 64;

    public static final class LobbyEntry {
        public final String roomCode;
        public final Types.PrivateLobbyFormat format;
        public final boolean bestOfThree;
        public final boolean allowSpectators;
        public final UUID hostSessionId;
        public final String hostUsername;
        public final String[] hostDecklist;
        public final String[] hostSideboard;
        public final long createdAtEpochMs;
        public final long expiresAtEpochMs;

        LobbyEntry(String roomCode,
                   Types.PrivateLobbyFormat format,
                   boolean bestOfThree,
                   boolean allowSpectators,
                   UUID hostSessionId,
                   String hostUsername,
                   String[] hostDecklist,
                   String[] hostSideboard,
                   long createdAtEpochMs,
                   long expiresAtEpochMs) {
            this.roomCode = roomCode;
            this.format = format;
            this.bestOfThree = bestOfThree;
            this.allowSpectators = allowSpectators;
            this.hostSessionId = hostSessionId;
            this.hostUsername = hostUsername == null ? "" : hostUsername;
            this.hostDecklist = hostDecklist == null ? new String[0] : Arrays.copyOf(hostDecklist, hostDecklist.length);
            this.hostSideboard = hostSideboard == null ? new String[0] : Arrays.copyOf(hostSideboard, hostSideboard.length);
            this.createdAtEpochMs = createdAtEpochMs;
            this.expiresAtEpochMs = expiresAtEpochMs;
        }

        public Types.PrivateLobbyStateP toProto(Types.PrivateLobbyStatus status,
                                                boolean isHost,
                                                String guestDisplayName,
                                                String matchId,
                                                String draftId,
                                                String errorMessage) {
            return Types.PrivateLobbyStateP.newBuilder()
                    .setRoomCode(roomCode)
                    .setFormat(format)
                    .setBestOfThree(bestOfThree)
                    .setAllowSpectators(allowSpectators)
                    .setStatus(status)
                    .setHostDisplayName(hostUsername)
                    .setGuestDisplayName(guestDisplayName == null ? "" : guestDisplayName)
                    .setMatchId(matchId == null ? "" : matchId)
                    .setDraftId(draftId == null ? "" : draftId)
                    .setExpiresAtEpochMs(expiresAtEpochMs)
                    .setErrorMessage(errorMessage == null ? "" : errorMessage)
                    .setIsHost(isHost)
                    .build();
        }
    }

    public static final class PrivateDraftSettings {
        public final String roomCode;
        public final boolean bestOfThree;
        public final boolean allowSpectators;

        public PrivateDraftSettings(String roomCode, boolean bestOfThree, boolean allowSpectators) {
            this.roomCode = roomCode == null ? "" : roomCode;
            this.bestOfThree = bestOfThree;
            this.allowSpectators = allowSpectators;
        }
    }

    public static final class JoinOutcome {
        public final LobbyEntry lobby;
        public final String errorMessage;
        public final boolean expired;

        private JoinOutcome(LobbyEntry lobby, String errorMessage, boolean expired) {
            this.lobby = lobby;
            this.errorMessage = errorMessage == null ? "" : errorMessage;
            this.expired = expired;
        }

        public boolean isOk() {
            return lobby != null && errorMessage.isEmpty();
        }

        static JoinOutcome ok(LobbyEntry lobby) {
            return new JoinOutcome(lobby, "", false);
        }

        static JoinOutcome error(String message, boolean expired) {
            return new JoinOutcome(null, message, expired);
        }
    }

    public static final class CancelOutcome {
        public final LobbyEntry cancelled;
        public final String errorMessage;

        private CancelOutcome(LobbyEntry cancelled, String errorMessage) {
            this.cancelled = cancelled;
            this.errorMessage = errorMessage == null ? "" : errorMessage;
        }

        public boolean isOk() {
            return cancelled != null && errorMessage.isEmpty();
        }
    }

    private final SecureRandom rng;
    private volatile LongSupplier clockMillis;
    private volatile long lobbyTtlMillis = DEFAULT_LOBBY_TTL_MILLIS;

    private final Map<String, LobbyEntry> waitingByCode = new HashMap<>();
    private final Map<UUID, String> waitingCodeByHostSession = new HashMap<>();
    private final Map<String, UUID> activeMatchByCode = new HashMap<>();
    private final Map<UUID, String> activeCodeByMatch = new HashMap<>();
    private final Map<UUID, PrivateDraftSettings> privateDraftSettings = new HashMap<>();
    private final Map<String, UUID> activeDraftByCode = new HashMap<>();
    private final Map<String, Long> recentlyExpiredCodes = new HashMap<>();

    public PrivateLobbyManager(LongSupplier clockMillis) {
        this(clockMillis, new SecureRandom());
    }

    PrivateLobbyManager(LongSupplier clockMillis, SecureRandom rng) {
        this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
        this.rng = Objects.requireNonNull(rng, "rng");
    }

    public void setClockMillis(LongSupplier clockMillis) {
        this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
    }

    public void setLobbyTtlMillis(long ttlMillis) {
        this.lobbyTtlMillis = Math.max(100L, ttlMillis);
    }

    public long getLobbyTtlMillis() {
        return lobbyTtlMillis;
    }

    /** Normalize user input (trim, strip hyphens/spaces, uppercase). Returns empty if malformed. */
    public static String normalizeRoomCode(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(ROOM_CODE_LENGTH);
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (Character.isWhitespace(c) || c == '-') {
                continue;
            }
            char upper = Character.toUpperCase(c);
            if (CODE_ALPHABET.indexOf(upper) < 0) {
                return "";
            }
            sb.append(upper);
        }
        return sb.length() == ROOM_CODE_LENGTH ? sb.toString() : "";
    }

    public synchronized LobbyEntry createLobby(UUID hostSessionId,
                                               String hostUsername,
                                               Types.PrivateLobbyFormat format,
                                               boolean bestOfThree,
                                               boolean allowSpectators,
                                               String[] hostDecklist,
                                               String[] hostSideboard) {
        long now = clockMillis.getAsLong();
        evictExpiredLocked(now);
        // Replace any existing waiting room hosted by this session so one host cannot spam rooms.
        if (hostSessionId != null) {
            String existingCode = waitingCodeByHostSession.remove(hostSessionId);
            if (existingCode != null) {
                waitingByCode.remove(existingCode);
            }
        }
        String code = generateUniqueCodeLocked();
        LobbyEntry entry = new LobbyEntry(
                code,
                format,
                bestOfThree,
                allowSpectators,
                hostSessionId,
                hostUsername,
                hostDecklist,
                hostSideboard,
                now,
                now + lobbyTtlMillis);
        waitingByCode.put(code, entry);
        if (hostSessionId != null) {
            waitingCodeByHostSession.put(hostSessionId, code);
        }
        recentlyExpiredCodes.remove(code);
        return entry;
    }

    public synchronized JoinOutcome inspectForJoin(String rawCode, UUID guestSessionId, String guestUsername) {
        long now = clockMillis.getAsLong();
        evictExpiredLocked(now);
        String code = normalizeRoomCode(rawCode);
        if (code.isEmpty()) {
            return JoinOutcome.error("Enter a valid 6-character room code.", false);
        }
        if (activeMatchByCode.containsKey(code) || activeDraftByCode.containsKey(code)) {
            return JoinOutcome.error("This private lobby has already started.", false);
        }
        LobbyEntry entry = waitingByCode.get(code);
        if (entry == null) {
            if (recentlyExpiredCodes.containsKey(code)) {
                return JoinOutcome.error("This private lobby has expired.", true);
            }
            return JoinOutcome.error("Room code not found or already closed.", false);
        }
        if (guestSessionId != null && guestSessionId.equals(entry.hostSessionId)) {
            return JoinOutcome.error("You cannot join your own private lobby.", false);
        }
        if (guestSessionId == null && guestUsername != null && guestUsername.equals(entry.hostUsername)) {
            return JoinOutcome.error("You cannot join your own private lobby.", false);
        }
        return JoinOutcome.ok(entry);
    }

    public synchronized LobbyEntry consumeWaitingLobby(String normalizedCode) {
        LobbyEntry entry = waitingByCode.remove(normalizedCode);
        if (entry != null && entry.hostSessionId != null) {
            waitingCodeByHostSession.remove(entry.hostSessionId, normalizedCode);
        }
        return entry;
    }

    public synchronized CancelOutcome cancelLobby(String rawCode, UUID requesterSessionId, String requesterUsername) {
        long now = clockMillis.getAsLong();
        evictExpiredLocked(now);
        String code = normalizeRoomCode(rawCode);
        if (code.isEmpty() && requesterSessionId != null) {
            code = waitingCodeByHostSession.getOrDefault(requesterSessionId, "");
        }
        if (code.isEmpty()) {
            return new CancelOutcome(null, "Room code not found or already closed.");
        }
        LobbyEntry entry = waitingByCode.get(code);
        if (entry == null) {
            return new CancelOutcome(null, "Room code not found or already closed.");
        }
        boolean ownsBySession = requesterSessionId != null && requesterSessionId.equals(entry.hostSessionId);
        boolean ownsByName = requesterSessionId == null && entry.hostSessionId == null
                && requesterUsername != null && requesterUsername.equals(entry.hostUsername);
        if (!ownsBySession && !ownsByName) {
            return new CancelOutcome(null, "Only the lobby host can cancel this room.");
        }
        waitingByCode.remove(code);
        if (entry.hostSessionId != null) {
            waitingCodeByHostSession.remove(entry.hostSessionId, code);
        }
        return new CancelOutcome(entry, "");
    }

    /** Cancel any waiting lobby hosted by a disconnected session. */
    public synchronized LobbyEntry cancelByHostSession(UUID hostSessionId) {
        if (hostSessionId == null) {
            return null;
        }
        String code = waitingCodeByHostSession.remove(hostSessionId);
        if (code == null) {
            return null;
        }
        return waitingByCode.remove(code);
    }

    /** Evict expired waiting lobbies and return the evicted entries so callers can notify hosts. */
    public synchronized List<LobbyEntry> evictExpiredLobbies() {
        return evictExpiredLocked(clockMillis.getAsLong());
    }

    private List<LobbyEntry> evictExpiredLocked(long now) {
        List<LobbyEntry> expired = new ArrayList<>();
        List<String> toRemove = new ArrayList<>();
        for (Map.Entry<String, LobbyEntry> entry : waitingByCode.entrySet()) {
            if (now >= entry.getValue().expiresAtEpochMs) {
                toRemove.add(entry.getKey());
            }
        }
        for (String code : toRemove) {
            LobbyEntry removed = waitingByCode.remove(code);
            if (removed != null) {
                if (removed.hostSessionId != null) {
                    waitingCodeByHostSession.remove(removed.hostSessionId, code);
                }
                recentlyExpiredCodes.put(code, now);
                expired.add(removed);
            }
        }
        // Keep recently-expired history bounded (1 hour retention).
        long cutoff = now - 60L * 60L * 1000L;
        recentlyExpiredCodes.entrySet().removeIf(e -> e.getValue() < cutoff);
        return expired;
    }

    public synchronized void registerActiveMatch(String roomCode, UUID matchId) {
        String code = normalizeRoomCode(roomCode);
        if (code.isEmpty() || matchId == null) {
            return;
        }
        activeMatchByCode.put(code, matchId);
        activeCodeByMatch.put(matchId, code);
    }

    public synchronized void unregisterActiveMatch(UUID matchId) {
        if (matchId == null) {
            return;
        }
        String code = activeCodeByMatch.remove(matchId);
        if (code != null) {
            activeMatchByCode.remove(code, matchId);
        }
    }

    public synchronized UUID resolveActiveMatchByRoomCode(String rawCode) {
        String code = normalizeRoomCode(rawCode);
        if (code.isEmpty()) {
            return null;
        }
        return activeMatchByCode.get(code);
    }

    public synchronized String getRoomCodeForMatch(UUID matchId) {
        return matchId == null ? "" : activeCodeByMatch.getOrDefault(matchId, "");
    }

    public synchronized void registerPrivateDraft(UUID draftId, String roomCode, boolean bestOfThree, boolean allowSpectators) {
        if (draftId == null) {
            return;
        }
        String code = normalizeRoomCode(roomCode);
        privateDraftSettings.put(draftId, new PrivateDraftSettings(code, bestOfThree, allowSpectators));
        if (!code.isEmpty()) {
            activeDraftByCode.put(code, draftId);
        }
    }

    public synchronized PrivateDraftSettings getPrivateDraftSettings(UUID draftId) {
        return draftId == null ? null : privateDraftSettings.get(draftId);
    }

    public synchronized PrivateDraftSettings consumePrivateDraftSettings(UUID draftId) {
        if (draftId == null) {
            return null;
        }
        PrivateDraftSettings settings = privateDraftSettings.remove(draftId);
        if (settings != null && !settings.roomCode.isEmpty()) {
            activeDraftByCode.remove(settings.roomCode, draftId);
        }
        return settings;
    }

    public synchronized int getWaitingLobbyCount() {
        evictExpiredLocked(clockMillis.getAsLong());
        return waitingByCode.size();
    }

    public synchronized LobbyEntry getWaitingLobby(String rawCode) {
        evictExpiredLocked(clockMillis.getAsLong());
        String code = normalizeRoomCode(rawCode);
        return code.isEmpty() ? null : waitingByCode.get(code);
    }

    public synchronized int activeLobbyCount() {
        return waitingByCode.size();
    }

    public synchronized void clear() {
        waitingByCode.clear();
        waitingCodeByHostSession.clear();
        activeMatchByCode.clear();
        activeCodeByMatch.clear();
        privateDraftSettings.clear();
        activeDraftByCode.clear();
        recentlyExpiredCodes.clear();
    }

    private String generateUniqueCodeLocked() {
        for (int attempt = 0; attempt < MAX_GENERATION_ATTEMPTS; attempt++) {
            StringBuilder sb = new StringBuilder(ROOM_CODE_LENGTH);
            for (int i = 0; i < ROOM_CODE_LENGTH; i++) {
                sb.append(CODE_ALPHABET.charAt(rng.nextInt(CODE_ALPHABET.length())));
            }
            String candidate = sb.toString().toUpperCase(Locale.ROOT);
            if (!waitingByCode.containsKey(candidate)
                    && !activeMatchByCode.containsKey(candidate)
                    && !activeDraftByCode.containsKey(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to allocate unique private lobby room code");
    }
}
