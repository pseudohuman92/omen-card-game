# Current verification timings

Update existing rows in place, never append duplicate workflow/mode rows. Historical evidence is in AGENTS_TIMING_HISTORY.md and historical AGENTS.md records. Values below are the latest identifiable representative measurements from the existing records, not newly executed tests. Refresh from newer matching reports when measured timing is available.

| Workflow / mode | Run ID | Revision | Seconds | Measurement scope / outcome |
| --- | --- | --- | ---: | --- |
| Server | 47660735926 | 4b6e096faee57c774a91575f629ac833140cdf810da2265f8245c192d9941822 | 129 | Last representative pass: full compilation and 330/330 tests. Latest run 47665674411 at b1d89ac6 failed test compilation after 134s; follow-up 47666246778 at b0c176 failed before report publication after 21s; run 47666582319 at 3f953646 failed before report publication after 16s; run 47666791020 at a95ecf94 completed verification but report publisher failed after 25s; run 47667181564 at 13ec29b9 completed verify in 20s but publisher failed and no revision-matched report was published; run 47669528790 at c42e8bed completed verify in 24s but publisher JSON decoding failed before report publication; run 47669752877 at 9e1dbaaa completed verify in 24s and published a harness_error fallback report, zero tests executed; run 47670092000 at b3216b76 completed verify in 24s and published a fallback report, verify script crashed at compiler-location regex line 168; run 47670608939 at 674f5158 completed verify in 24s, test compilation failed at TransformCheckpointTransactionTest.java:43 and :55. None is representative; retain last usable passing duration |
| Standalone integration | 47660736074 | 4b6e096faee57c774a91575f629ac833140cdf810da2265f8245c192d9941822 | 130 | Workflow creation through report publication; full integration passed 118/118 |
| Client graphical | 47447437032 | 25589a78 | 212 | Creation through final update; passed |
| Client headless | — | — | — | No representative standalone measurement established here; five-minute fallback |
| Client combined dual-renderer | 47660735885 | 4b6e096faee57c774a91575f629ac833140cdf810da2265f8245c192d9941822 | 448 | Workflow creation through report publication; headless and Forward Plus graphical full suites passed |
| Catalogue validation | 47332070358 | d1ab2479e15c4f5c44714dbe30cea0fdd21d7fa58d8ea381368505d984c5bfef | 17 | End-to-end through publication |
| Environment verification | — | — | — | No measured duration established here; five-minute fallback |
| Protocol schema | 47665674448 | b1d89ac6f7e8f66c3282ba0a75d646e1c7234d7023916e0283fc679b39b5ec15 | 41 | Workflow creation through report publication; schema layout, tests, Godot generation and binding drift check reported passed |
| Native artwork | 47599994287 | 52e78c632cb3ff68d6d71ab8e8e54aa18d6aee6c69c944eb0c08809e548bb264 | 27 | Creation through completion including publication; passed |
