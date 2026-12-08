# Current verification timings

Update existing rows in place, never append duplicate workflow/mode rows. Historical evidence is in AGENTS_TIMING_HISTORY.md and historical AGENTS.md records. Values below are the latest identifiable representative measurements from the existing records, not newly executed tests. Refresh from newer matching reports when measured timing is available.

| Workflow / mode | Run ID | Revision | Seconds | Measurement scope / outcome |
| --- | --- | --- | ---: | --- |
| Server | 48167384713 | 3da37dcd0c3a31dfaf89c2c6c886819e3dfd51d8c750cc98ea41b976485f3d6a | 208 | 950 executed, 2 failures; parameterized failure identities missing. Actions 21:32:24Z–21:35:52Z. |
| Standalone integration | 48167384557 | 3da37dcd0c3a31dfaf89c2c6c886819e3dfd51d8c750cc98ea41b976485f3d6a | 231 | Full 120/120 executed and passed; verify succeeded. Actions 21:32:24Z–21:36:15Z. |
| Client graphical | 47447437032 | 25589a78 | 212 | Last representative pass: creation through final update; passed. Latest run 47678246973 at 042ea145 completed after 720s but did not publish a revision-matched report; latest available report remains 47675469859 at 8b1147ba with live-integration collection_timeout. Retain the last usable passing duration |
| Client headless | — | — | — | No representative standalone measurement established here; five-minute fallback |
| Client combined dual-renderer | 47660735885 | 4b6e096faee57c774a91575f629ac833140cdf810da2265f8245c192d9941822 | 448 | Workflow creation through report publication; headless and Forward Plus graphical full suites passed |
| Catalogue validation | 48091351698 | 162abd9c41c924a4834ade61855e67ed293d6ac23f4f2a534cb68db86189ccd0 | 18 | 257 records, 26 Transform pairs, zero missing classes, 257 artwork matches, one legacy extra class base.SkyMarcher; Actions created 15:15:41Z through updated 15:15:59Z. |
| Environment verification | — | — | — | No measured duration established here; five-minute fallback |
| Protocol schema | 47726045290 | 36196e92cf7a44e46b26159b12d3f54b70668312705b2d0491a3dbb06d4bd972 | 32 | Actions creation to final update (00:59:45Z–01:00:17Z); schema, tests, regeneration, binding drift and report publication passed. |
| Native artwork | 47599994287 | 52e78c632cb3ff68d6d71ab8e8e54aa18d6aee6c69c944eb0c08809e548bb264 | 27 | Creation through completion including publication; passed |

| Protocol binding generation | 47724989339 | faaab1d5331bd49324c3a02be743a3bc96e9a6941e55475b291fcf41463f8c23 | 202 | Actions creation to completion (00:49:53Z–00:53:15Z); generation and binding publication passed. |