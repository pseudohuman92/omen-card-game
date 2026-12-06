# Current verification timings

Update existing rows in place, never append duplicate workflow/mode rows. Historical evidence is in AGENTS_TIMING_HISTORY.md and historical AGENTS.md records. Values below are the latest identifiable representative measurements from the existing records, not newly executed tests. Refresh from newer matching reports when measured timing is available.

| Workflow / mode | Run ID | Revision | Seconds | Measurement scope / outcome |
| --- | --- | --- | ---: | --- |
| Server | 47623433502 | 58dfa0e394230d2e | 101 | Workflow creation through report publication; compilation passed, 326 tests, 1 inventory assertion failure in MulticolorCardsTest; zero errors/skips |
| Standalone integration | 47446500874 | 4fb01b29 | 118 | Creation through final update; passed |
| Client graphical | 47447437032 | 25589a78 | 212 | Creation through final update; passed |
| Client headless | — | — | — | No representative standalone measurement established here; five-minute fallback |
| Client combined dual-renderer | 47448077285 | 8894d45c | 553 | Creation through final update; both reports passed |
| Catalogue validation | 47332070358 | d1ab2479e15c4f5c44714dbe30cea0fdd21d7fa58d8ea381368505d984c5bfef | 17 | End-to-end through publication |
| Environment verification | — | — | — | No measured duration established here; five-minute fallback |
| Native artwork | 47599994287 | 52e78c632cb3ff68d6d71ab8e8e54aa18d6aee6c69c944eb0c08809e548bb264 | 27 | Creation through completion including publication; passed |
