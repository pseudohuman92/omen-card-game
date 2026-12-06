# Current verification timings

Update existing rows in place, never append duplicate workflow/mode rows. Historical evidence is in AGENTS_TIMING_HISTORY.md and historical AGENTS.md records. Values below are the latest identifiable representative measurements from the existing records, not newly executed tests. Refresh from newer matching reports when measured timing is available.

| Workflow / mode | Run ID | Revision | Seconds | Measurement scope / outcome |
| --- | --- | --- | ---: | --- |
| Server | 47660735926 | 4b6e096faee57c774a91575f629ac833140cdf810da2265f8245c192d9941822 | 129 | Workflow creation through report publication; full compilation and 330/330 tests passed, zero failures/errors/skips |
| Standalone integration | 47660736074 | 4b6e096faee57c774a91575f629ac833140cdf810da2265f8245c192d9941822 | 130 | Workflow creation through report publication; full integration passed 118/118 |
| Client graphical | 47447437032 | 25589a78 | 212 | Creation through final update; passed |
| Client headless | — | — | — | No representative standalone measurement established here; five-minute fallback |
| Client combined dual-renderer | 47660735885 | 4b6e096faee57c774a91575f629ac833140cdf810da2265f8245c192d9941822 | 448 | Workflow creation through report publication; headless and Forward Plus graphical full suites passed |
| Catalogue validation | 47332070358 | d1ab2479e15c4f5c44714dbe30cea0fdd21d7fa58d8ea381368505d984c5bfef | 17 | End-to-end through publication |
| Environment verification | — | — | — | No measured duration established here; five-minute fallback |
| Protocol schema | 47660735790 | 4b6e096faee57c774a91575f629ac833140cdf810da2265f8245c192d9941822 | 43 | Workflow creation through report publication; clean checkout, schema tests, Godot generation and binding drift checks passed |
| Native artwork | 47599994287 | 52e78c632cb3ff68d6d71ab8e8e54aa18d6aee6c69c944eb0c08809e548bb264 | 27 | Creation through completion including publication; passed |
