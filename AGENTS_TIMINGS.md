# Current verification timings

Update existing rows in place, never append duplicate workflow/mode rows. Historical evidence is in AGENTS_TIMING_HISTORY.md and historical AGENTS.md records. Values below are the latest identifiable representative measurements from the existing records, not newly executed tests. Refresh from newer matching reports when measured timing is available.

| Workflow / mode | Run ID | Revision | Seconds | Measurement scope / outcome |
| --- | --- | --- | ---: | --- |
| Server | 47680105861 | 26cc53835c0a7ba65b0438f29ea50b0d84840626e54bcc7c2188bb67347023e8 | 15088 | Full compilation and 331/331 tests passed; Actions creation to final update including queue and publication (17:36:11Z to 21:47:39Z). |
| Standalone integration | 47660736074 | 4b6e096faee57c774a91575f629ac833140cdf810da2265f8245c192d9941822 | 130 | Last representative pass: full integration passed 118/118. Latest run 47678247030 at 042ea145 completed in 112s end-to-end; 5 checks, one collection_timeout during card-collection retrieval with invalid UTF-8. Retain the last usable passing duration |
| Client graphical | 47447437032 | 25589a78 | 212 | Last representative pass: creation through final update; passed. Latest run 47678246973 at 042ea145 completed after 720s but did not publish a revision-matched report; latest available report remains 47675469859 at 8b1147ba with live-integration collection_timeout. Retain the last usable passing duration |
| Client headless | — | — | — | No representative standalone measurement established here; five-minute fallback |
| Client combined dual-renderer | 47660735885 | 4b6e096faee57c774a91575f629ac833140cdf810da2265f8245c192d9941822 | 448 | Workflow creation through report publication; headless and Forward Plus graphical full suites passed |
| Catalogue validation | 47332070358 | d1ab2479e15c4f5c44714dbe30cea0fdd21d7fa58d8ea381368505d984c5bfef | 17 | End-to-end through publication |
| Environment verification | — | — | — | No measured duration established here; five-minute fallback |
| Protocol schema | 47665674448 | b1d89ac6f7e8f66c3282ba0a75d646e1c7234d7023916e0283fc679b39b5ec15 | 41 | Workflow creation through report publication; schema layout, tests, Godot generation and binding drift check reported passed |
| Native artwork | 47599994287 | 52e78c632cb3ff68d6d71ab8e8e54aa18d6aee6c69c944eb0c08809e548bb264 | 27 | Creation through completion including publication; passed |

| Protocol binding generation | 47675307835 | 7d3f5c67 | 16 | Read-only checkout passed; combined schema-check/CLI-regression step failed before Godot generation. Split the two checks and simplified the static CLI contract assertion. |