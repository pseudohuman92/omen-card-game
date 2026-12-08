# Current verification timings

Update existing rows in place, never append duplicate workflow/mode rows. Historical evidence is in AGENTS_TIMING_HISTORY.md and historical AGENTS.md records. Values below are the latest identifiable representative measurements from the existing records, not newly executed tests. Refresh from newer matching reports when measured timing is available.

| Workflow / mode | Run ID | Revision | Seconds | Measurement scope / outcome |
| --- | --- | --- | ---: | --- |
| Server | 48145275931 | c4900e14c6605a0f94db64639c4613487b61d5bfb718f604b21d62b3bc117997 | 100 | Full 586/586 passed; Actions created 19:42:44Z through updated 19:44:24Z, end-to-end. |
| Standalone integration | 48142886766 | 87df0124b4e512cece7d0735c81106699f542940a2aa7fe306d06a8e9293c87a | 115 | Last representative full 120/120 pass (19:30:41Z–19:32:36Z). Run 48145275947 at c4900e14c6605a0f94db64639c4613487b61d5bfb718f604b21d62b3bc117997 concluded success with verify skipped; no new integration checks or matching report. |
| Client graphical | 47447437032 | 25589a78 | 212 | Last representative pass: creation through final update; passed. Latest run 47678246973 at 042ea145 completed after 720s but did not publish a revision-matched report; latest available report remains 47675469859 at 8b1147ba with live-integration collection_timeout. Retain the last usable passing duration |
| Client headless | — | — | — | No representative standalone measurement established here; five-minute fallback |
| Client combined dual-renderer | 47660735885 | 4b6e096faee57c774a91575f629ac833140cdf810da2265f8245c192d9941822 | 448 | Workflow creation through report publication; headless and Forward Plus graphical full suites passed |
| Catalogue validation | 48091351698 | 162abd9c41c924a4834ade61855e67ed293d6ac23f4f2a534cb68db86189ccd0 | 18 | 257 records, 26 Transform pairs, zero missing classes, 257 artwork matches, one legacy extra class base.SkyMarcher; Actions created 15:15:41Z through updated 15:15:59Z. |
| Environment verification | — | — | — | No measured duration established here; five-minute fallback |
| Protocol schema | 47726045290 | 36196e92cf7a44e46b26159b12d3f54b70668312705b2d0491a3dbb06d4bd972 | 32 | Actions creation to final update (00:59:45Z–01:00:17Z); schema, tests, regeneration, binding drift and report publication passed. |
| Native artwork | 47599994287 | 52e78c632cb3ff68d6d71ab8e8e54aa18d6aee6c69c944eb0c08809e548bb264 | 27 | Creation through completion including publication; passed |

| Protocol binding generation | 47724989339 | faaab1d5331bd49324c3a02be743a3bc96e9a6941e55475b291fcf41463f8c23 | 202 | Actions creation to completion (00:49:53Z–00:53:15Z); generation and binding publication passed. |