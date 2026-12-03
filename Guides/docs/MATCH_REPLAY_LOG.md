# Match replay log

Live matches write one UTF-8 JSON Lines file to `match-logs/`, named by UTC start time and match UUID. Set the `visitor.match.log.dir` Java system property to move the directory. The directory is ignored by Git.

Each line is an ordered record:

- `start` identifies both players and contains their shuffled, ordered starting decks as full `CardP` objects with stable card IDs.
- `action` contains a client action or a server history message.
- `snapshot` contains a complete `GameStateP` in `state` and both ordered decks in `decks`. Both players' hands are present, including cards that were hidden during live play. Each action or resolution that updates the players produces another snapshot.
- `end` names the winner. A final full-information snapshot precedes it.

Snapshots use protobuf JSON field names. A replay viewer can render successive snapshots with the client's card and board scenes. The two hand lists and ordered decks are deliberately unredacted because the file is a post-match record; do not expose it to live players during a match. The server flushes each record so a partial replay remains usable after a crash.
