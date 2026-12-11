package com.visitor.game.parts;

import com.google.gson.Gson;
import com.google.protobuf.Message;
import com.google.protobuf.util.JsonFormat;
import com.visitor.card.Card;
import com.visitor.game.Player;
import com.visitor.protocol.Types;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Writes an ordered JSONL replay stream for one match. The match owner thread calls it in game
 * order, so sequence numbers correspond to actions and snapshots. Unlike live player messages,
 * snapshots include both hidden hands and ordered decks; logs must stay server-side during play.
 */
final class MatchRecorder implements AutoCloseable {
    private static final Logger LOG = Logger.getLogger(MatchRecorder.class.getName());
    private static final JsonFormat.Printer JSON = JsonFormat.printer().omittingInsignificantWhitespace();
    private static final Gson GSON = new Gson();
    private final Path file;
    private final BufferedWriter writer;
    private UUID firstPlayerId;
    private UUID secondPlayerId;
    private long sequence;
    // Match-owner transaction buffer: no replay line escapes an aborted operation.
    private List<String> pendingLines;
    private long pendingSequenceStart;
    private boolean stagingTerminal;

    void beginTransaction() {
        if(pendingLines!=null)throw new IllegalStateException("Recorder transaction already active");
        pendingSequenceStart=sequence;
        pendingLines=new ArrayList<>();
    }

    void abortTransaction() {
        if(pendingLines==null)throw new IllegalStateException("No recorder transaction");
        pendingLines=null;
        sequence=pendingSequenceStart;
    }

    void commitTransaction() {
        if(pendingLines==null)throw new IllegalStateException("No recorder transaction");
        List<String> committed=pendingLines;
        pendingLines=null;
        for(String line:committed) {
            try { write(line); }
            catch(IOException e) { fail(e); }
        }
    }

    boolean isTransactionOpen() { return pendingLines != null; }

    private MatchRecorder(Path file, BufferedWriter writer) {
        this.file = file;
        this.writer = writer;
    }

    Path getFile() { return file; }

    static MatchRecorder create(UUID matchId) {
        try {
            Path dir = Path.of(System.getProperty("visitor.match.log.dir", "match-logs"));
            Files.createDirectories(dir);
            String timestamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(java.time.ZoneOffset.UTC)
                    .format(Instant.now());
            Path file = dir.resolve(timestamp + "-" + matchId + ".jsonl");
            return new MatchRecorder(file, Files.newBufferedWriter(file, StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE));
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Could not open match replay log", e);
            return null;
        }
    }

    static MatchRecorder create(Path file) {
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            return new MatchRecorder(file, Files.newBufferedWriter(file, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE));
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Could not open match replay log", e);
            return null;
        }
    }

    void start(Game game, Player first, Player second) {
        // Called after the opening shuffle and before drawing, preserving the original deck order.
        firstPlayerId = first.getId();
        secondPlayerId = second.getId();
        try {
            write("{\"type\":\"start\",\"matchId\":" + quote(game.id.toString())
                    + ",\"seed\":" + game.getMatchSeed()
                    + ",\"turnPlayerId\":" + quote(game.turnPlayer.toString())
                    + ",\"players\":[" + playerStart(first) + "," + playerStart(second) + "]}");
        } catch (IOException e) { fail(e); }
    }

    private String playerStart(Player player) throws IOException {
        return "{\"id\":" + quote(player.getId().toString())
                + ",\"name\":" + quote(player.username)
                + ",\"decklist\":" + GSON.toJson(player.getOriginalDecklist())
                + ",\"startingDeck\":" + deck(player) + "}";
    }

    private String deck(Player player) throws IOException {
        List<String> cards = new ArrayList<>();
        for (Card card : player.deck) cards.add(JSON.print(card.toCardMessage().build()));
        return "[" + String.join(",", cards) + "]";
    }

    /** Serialize snapshot and terminal record together before replay publication. */
    void terminal(Game game,UUID winnerId) {
        if(pendingLines!=null)throw new IllegalStateException("Terminal during staged recorder transaction");
        beginTransaction();
        stagingTerminal=true;
        try {
            snapshot(game);
            end(winnerId);
            stagingTerminal=false;
            commitTransaction();
        } catch(RuntimeException | Error failure) {
            stagingTerminal=false;
            if(pendingLines!=null)abortTransaction();
            throw failure;
        }
    }

    void snapshot(Game game) {
        if(pendingLines!=null && !stagingTerminal)
            throw new IllegalStateException("Recorder snapshot during staged transaction");
        if (firstPlayerId == null || secondPlayerId == null) return;
        try {
            UUID firstId = firstPlayerId;
            UUID secondId = secondPlayerId;
            // Reuse the normal board serializer, then add the fields it intentionally hides live.
            Types.GameStateP.Builder state = game.toGameState(firstId, false);
            state.getOpponentBuilder().clearHand().addAllHand(game.getPlayer(secondId).toPlayerMessage(true).getHandList());
            String decks = "{" + quote(firstId.toString()) + ":" + deck(game.getPlayer(firstId)) + ","
                    + quote(secondId.toString()) + ":" + deck(game.getPlayer(secondId)) + "}";
            write("{\"type\":\"snapshot\",\"sequence\":" + sequence++ + ",\"state\":"
                    + JSON.print(state.build()) + ",\"decks\":" + decks + "}");
        } catch (IOException e) { fail(e); }
    }

    void action(Object action) {
        action(null, action);
    }

    void action(UUID sender, Object action) {
        try {
            String body = action instanceof Message ? JSON.print((Message) action) : quote(String.valueOf(action));
            String senderField = sender == null ? "" : ",\"sender\":" + quote(sender.toString());
            write("{\"type\":\"action\",\"sequence\":" + sequence++ + senderField + ",\"message\":" + body + "}");
        } catch (IOException e) { fail(e); }
    }

    void end(UUID winnerId) {
        if(pendingLines!=null && !stagingTerminal)
            throw new IllegalStateException("Recorder terminal record during staged transaction");
        try { write("{\"type\":\"end\",\"winnerId\":" + quote(winnerId.toString()) + "}"); }
        catch (IOException e) { fail(e); }
    }

    private void write(String line) throws IOException {
        if(pendingLines!=null) {
            pendingLines.add(line);
            return;
        }
        // A crash may truncate the last record, but completed records remain replayable.
        writer.write(line);
        writer.newLine();
        writer.flush();
    }

    private static String quote(String value) {
        return GSON.toJson(value);
    }

    private void fail(IOException e) { LOG.log(Level.WARNING, "Could not write match replay log", e); }

    @Override public void close() {
        try { writer.close(); } catch (IOException e) { fail(e); }
    }
}
