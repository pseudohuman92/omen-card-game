# Current verification timings

Update existing rows in place, never append duplicate workflow/mode rows. Historical evidence is in AGENTS_TIMING_HISTORY.md and historical AGENTS.md records. Values below are the latest identifiable representative measurements from the existing records, not newly executed tests. Refresh from newer matching reports when measured timing is available.

| Workflow / mode | Run ID | Revision | Seconds | Measurement scope / outcome |
| --- | --- | --- | ---: | --- |
| Server | 48298176745 | 39c3fe2d2370f6a8053a06fa7c6b14dc75e2c30c25d6439197e70311a29ce07e | 98 | Revision-matched runner-reports full 1153/1153 passed, zero failures/errors/skips; Actions 12:06:27Z–12:08:05Z including publication. |
| Standalone integration | 48298176848 | 39c3fe2d2370f6a8053a06fa7c6b14dc75e2c30c25d6439197e70311a29ce07e | 100 | Revision-matched runner-reports 120/120 passed; Actions 12:06:28Z–12:08:08Z including publication. |
| Client graphical | 47447437032 | 25589a78 | 212 | Last representative pass: creation through final update; passed. Latest run 47678246973 at 042ea145 completed after 720s but did not publish a revision-matched report; latest available report remains 47675469859 at 8b1147ba with live-integration collection_timeout. Retain the last usable passing duration |
| Client headless | — | — | — | No representative standalone measurement established here; five-minute fallback |
| Client combined dual-renderer | 47660735885 | 4b6e096faee57c774a91575f629ac833140cdf810da2265f8245c192d9941822 | 448 | Workflow creation through report publication; headless and Forward Plus graphical full suites passed |
| Catalogue validation | 48297669817 | c78696839315d9f02eb6e75dfaf584c19ba7d44ee06a8edb6bc2e024f8927bf5 | 17 | Revision-matched runner-reports passed: 257 records, 26 Transform pairs, zero missing/extra classes, 257 artwork matches; Actions 12:03:34Z–12:03:51Z. |
| Environment verification | — | — | — | No measured duration established here; five-minute fallback |
| Protocol schema | 47726045290 | 36196e92cf7a44e46b26159b12d3f54b70668312705b2d0491a3dbb06d4bd972 | 32 | Actions creation to final update (00:59:45Z–01:00:17Z); schema, tests, regeneration, binding drift and report publication passed. |
| Native artwork | 47599994287 | 52e78c632cb3ff68d6d71ab8e8e54aa18d6aee6c69c944eb0c08809e548bb264 | 27 | Creation through completion including publication; passed |

| Protocol binding generation | 47724989339 | faaab1d5331bd49324c3a02be743a3bc96e9a6941e55475b291fcf41463f8c23 | 202 | Actions creation to completion (00:49:53Z–00:53:15Z); generation and binding publication passed. |