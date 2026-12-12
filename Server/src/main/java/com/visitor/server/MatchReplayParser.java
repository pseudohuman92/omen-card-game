package com.visitor.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.protobuf.util.JsonFormat;
import com.visitor.persistence.ReplayCodec;
import com.visitor.protocol.ServerMessages;
import com.visitor.protocol.Types;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Parses gzipped JSONL match replays produced by {@code MatchRecorder} into typed
 * {@link ServerMessages.MatchReplayResponse} frames for the read-only client Replay Viewer.
 */
public final class MatchReplayParser {
    public static final int DEFAULT_FRAME_LIMIT = 400;
    public static final int MAX_FRAME_LIMIT = 800;

    private static final JsonFormat.Parser PROTO_JSON_PARSER =
            JsonFormat.parser().ignoringUnknownFields();

    private MatchReplayParser() {
    }

    public static ServerMessages.MatchReplayResponse parseGzippedReplay(
            String matchId,
            Types.MatchSummaryP summaryProto,
            byte[] gzippedJsonl,
            int requestedOffset,
            int requestedLimit) throws IOException {
        byte[] raw = ReplayCodec.gunzip(gzippedJsonl);
        return parseRawJsonl(matchId, summaryProto, raw, requestedOffset, requestedLimit);
    }

    public static ServerMessages.MatchReplayResponse parseRawJsonl(
            String matchId,
            Types.MatchSummaryP summaryProto,
            byte[] rawJsonl,
            int requestedOffset,
            int requestedLimit) throws IOException {
        String player1Id = "";
        String player1Name = "";
        String player2Id = "";
        String player2Name = "";
        String winnerId = "";
        int currentTurn = 0;
        String lastTurnPlayer = "";
        int maxTurn = 0;

        List<Types.ReplayFrameP> allFrames = new ArrayList<>();
        String pendingActionSummary = "Match Start";

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new ByteArrayInputStream(rawJsonl), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                JsonObject obj;
                try {
                    JsonElement parsed = JsonParser.parseString(trimmed);
                    if (!parsed.isJsonObject()) {
                        continue;
                    }
                    obj = parsed.getAsJsonObject();
                } catch (RuntimeException ignored) {
                    continue;
                }
                String type = getString(obj, "type");
                if ("start".equals(type)) {
                    JsonArray players = obj.has("players") && obj.get("players").isJsonArray()
                            ? obj.getAsJsonArray("players") : null;
                    if (players != null) {
                        if (players.size() > 0 && players.get(0).isJsonObject()) {
                            JsonObject p1 = players.get(0).getAsJsonObject();
                            player1Id = getString(p1, "id");
                            player1Name = getString(p1, "name");
                        }
                        if (players.size() > 1 && players.get(1).isJsonObject()) {
                            JsonObject p2 = players.get(1).getAsJsonObject();
                            player2Id = getString(p2, "id");
                            player2Name = getString(p2, "name");
                        }
                    }
                } else if ("action".equals(type)) {
                    pendingActionSummary = summarizeAction(obj, player1Id, player1Name, player2Id, player2Name);
                } else if ("snapshot".equals(type)) {
                    if (!obj.has("state") || !obj.get("state").isJsonObject()) {
                        continue;
                    }
                    long seq = obj.has("sequence") && obj.get("sequence").isJsonPrimitive()
                            ? obj.get("sequence").getAsLong() : allFrames.size();
                    Types.GameStateP.Builder stateBuilder = Types.GameStateP.newBuilder();
                    try {
                        PROTO_JSON_PARSER.merge(obj.get("state").toString(), stateBuilder);
                    } catch (IOException ignored) {
                        continue;
                    }
                    Types.GameStateP state = stateBuilder.build();
                    String tp = state.getTurnPlayer() != null ? state.getTurnPlayer() : "";
                    if (currentTurn == 0) {
                        currentTurn = 1;
                        lastTurnPlayer = tp;
                    } else if (!tp.isEmpty() && !tp.equals(lastTurnPlayer)) {
                        currentTurn++;
                        lastTurnPlayer = tp;
                    }
                    int turnNum = Math.max(1, currentTurn);
                    if (turnNum > maxTurn) {
                        maxTurn = turnNum;
                    }
                    String phaseLabel = formatPhaseLabel(state.getPhase());
                    String activeId = state.getActivePlayer() != null ? state.getActivePlayer() : "";
                    if (player1Id.isEmpty() && state.hasPlayer()) {
                        player1Id = state.getPlayer().getId();
                        player1Name = state.getPlayer().getUsername();
                    }
                    if (player2Id.isEmpty() && state.hasOpponent()) {
                        player2Id = state.getOpponent().getId();
                        player2Name = state.getOpponent().getUsername();
                    }
                    allFrames.add(Types.ReplayFrameP.newBuilder()
                            .setSequence(seq)
                            .setTurnNumber(turnNum)
                            .setActivePlayerId(activeId)
                            .setPhaseLabel(phaseLabel)
                            .setActionSummary(pendingActionSummary)
                            .setState(state)
                            .build());
                    pendingActionSummary = "State Update";
                } else if ("end".equals(type)) {
                    winnerId = getString(obj, "winnerId");
                }
            }
        }

        int totalFrames = allFrames.size();
        int offset = Math.max(0, Math.min(requestedOffset, totalFrames));
        int effectiveLimit = requestedLimit <= 0
                ? DEFAULT_FRAME_LIMIT
                : Math.min(requestedLimit, MAX_FRAME_LIMIT);
        int endExclusive = Math.min(totalFrames, offset + effectiveLimit);

        ServerMessages.MatchReplayResponse.Builder resp = ServerMessages.MatchReplayResponse.newBuilder()
                .setSuccess(true)
                .setMatchId(matchId == null ? "" : matchId)
                .setPlayer1Id(player1Id)
                .setPlayer1Name(player1Name)
                .setPlayer2Id(player2Id)
                .setPlayer2Name(player2Name)
                .setWinnerId(winnerId)
                .setTotalTurns(maxTurn)
                .setTotalFrames(totalFrames)
                .setFrameOffset(offset);
        if (summaryProto != null) {
            resp.setSummary(summaryProto);
        }
        for (int i = offset; i < endExclusive; i++) {
            resp.addFrames(allFrames.get(i));
        }
        return resp.build();
    }

    private static String summarizeAction(JsonObject actionObj,
                                          String p1Id, String p1Name,
                                          String p2Id, String p2Name) {
        String sender = getString(actionObj, "sender");
        String actor = sender.equals(p1Id) && !p1Name.isEmpty() ? p1Name
                : (sender.equals(p2Id) && !p2Name.isEmpty() ? p2Name : "");
        String verb = "Action";
        if (actionObj.has("message")) {
            JsonElement msg = actionObj.get("message");
            if (msg.isJsonObject()) {
                JsonObject m = msg.getAsJsonObject();
                if (!m.keySet().isEmpty()) {
                    String key = m.keySet().iterator().next();
                    verb = humanizeCamelCase(key);
                }
            } else if (msg.isJsonPrimitive()) {
                verb = msg.getAsString();
            }
        }
        return actor.isEmpty() ? verb : (actor + ": " + verb);
    }

    private static String formatPhaseLabel(Types.Phase phase) {
        if (phase == null) {
            return "Main";
        }
        String raw = phase.name().replace('_', ' ').toLowerCase(Locale.ROOT);
        if (raw.isEmpty()) {
            return "Main";
        }
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
    }

    private static String humanizeCamelCase(String key) {
        if (key == null || key.isEmpty()) {
            return "Action";
        }
        StringBuilder sb = new StringBuilder(key.length() + 4);
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            if (i == 0) {
                sb.append(Character.toUpperCase(c));
            } else if (Character.isUpperCase(c)) {
                sb.append(' ').append(c);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String getString(JsonObject obj, String field) {
        if (obj == null || !obj.has(field) || obj.get(field).isJsonNull()) {
            return "";
        }
        JsonElement el = obj.get(field);
        return el.isJsonPrimitive() ? el.getAsString() : "";
    }
}
