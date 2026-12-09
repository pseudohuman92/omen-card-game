# Current verification timings

Update existing rows in place, never append duplicate workflow/mode rows. Historical evidence is in AGENTS_TIMING_HISTORY.md and historical AGENTS.md records. Values below are the latest identifiable representative measurements from the existing records, not newly executed tests. Refresh from newer matching reports when measured timing is available.

| Workflow / mode | Run ID | Revision | Seconds | Measurement scope / outcome |
| --- | --- | --- | ---: | --- |
| Server | 48232548954 | ea0970bb9bea4f34cc8e681d52bec219a6cadd7e156bd6007920758e3052bb5d | 94 | Revision-matched runner-reports full 1149/1149 passed, zero failures/errors/skips; Actions 04:59:17Z–05:00:51Z including publication. |
| Standalone integration | 48232548970 | ea0970bb9bea4f34cc8e681d52bec219a6cadd7e156bd6007920758e3052bb5d | 97 | Revision-matched runner-reports 120/120 passed; Actions 04:59:17Z–05:00:54Z including publication (report's stage duration 56s is not full elapsed). |
| Client graphical | 47447437032 | 25589a78 | 212 | Last representative pass: creation through final update; passed. Latest run 47678246973 at 042ea145 completed after 720s but did not publish a revision-matched report; latest available report remains 47675469859 at 8b1147ba with live-integration collection_timeout. Retain the last usable passing duration |
| Client headless | — | — | — | No representative standalone measurement established here; five-minute fallback |
| Client combined dual-renderer | 47660735885 | 4b6e096faee57c774a91575f629ac833140cdf810da2265f8245c192d9941822 | 448 | Workflow creation through report publication; headless and Forward Plus graphical full suites passed |
| Catalogue validation | 48225274651 | 02c9186e2b2dba6632b2942ce3a2d408c71d2d5aa6df358d6c13eb94235af624 | 17 | GitHub Actions completed/success, matching head SHA; created 04:01:25Z, updated 04:01:42Z including workflow completion. Independently retrieved runner-reports: passed, 257 records, 26 Transform pairs, zero missing/extra classes, 257 artwork matches. |
| Environment verification | — | — | — | No measured duration established here; five-minute fallback |
| Protocol schema | 47726045290 | 36196e92cf7a44e46b26159b12d3f54b70668312705b2d0491a3dbb06d4bd972 | 32 | Actions creation to final update (00:59:45Z–01:00:17Z); schema, tests, regeneration, binding drift and report publication passed. |
| Native artwork | 47599994287 | 52e78c632cb3ff68d6d71ab8e8e54aa18d6aee6c69c944eb0c08809e548bb264 | 27 | Creation through completion including publication; passed |

| Protocol binding generation | 47724989339 | faaab1d5331bd49324c3a02be743a3bc96e9a6941e55475b291fcf41463f8c23 | 202 | Actions creation to completion (00:49:53Z–00:53:15Z); generation and binding publication passed. |