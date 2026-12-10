# Historical verification timings (retired)

**Retired (2026-12-10):** Remote CI / `runner-reports` verification and wait-timing polling are removed globally in `AGENTS.md`; verify changes by running tests locally and acting directly on their local results. Historical records below and in `AGENTS_TIMING_HISTORY.md` are retained for reference only; do not update or wait on these timings.

| Workflow / mode | Run ID | Revision | Seconds | Measurement scope / outcome |
| --- | --- | --- | ---: | --- |
| Server | 48348648903 | b33323cd83975a4017ca7cbb45e39b7d1d5e015763945a121b4f36bad6b6b276 | 96 | Revision-matched runner-reports 1220/1220 passed; Actions 16:24:35Z–16:26:11Z including publication. |
| Standalone integration | 48348648783 | b33323cd83975a4017ca7cbb45e39b7d1d5e015763945a121b4f36bad6b6b276 | 106 | Revision-matched runner-reports 120/120 passed; Actions 16:24:35Z–16:26:21Z; verify executed, not historical reuse. |
| Client graphical | 47447437032 | 25589a78 | 212 | Last representative pass: creation through final update; passed. Latest run 47678246973 at 042ea145 completed after 720s but did not publish a revision-matched report; latest available report remains 47675469859 at 8b1147ba with live-integration collection_timeout. Retain the last usable passing duration |
| Client headless | — | — | — | No representative standalone measurement established here; five-minute fallback |
| Client combined dual-renderer | 47660735885 | 4b6e096faee57c774a91575f629ac833140cdf810da2265f8245c192d9941822 | 448 | Workflow creation through report publication; headless and Forward Plus graphical full suites passed |
| Catalogue validation | 48334765701 | beb4c77a6f081a73b7fb8001abc503d5fa45dda214ee566a0dd97a9f0fa98b3c | 24 | Revision-matched catalogue workflow and runner-reports succeeded; Actions 15:19:08Z–15:19:32Z including publication. |
| Environment verification | — | — | — | No measured duration established here; five-minute fallback |
| Protocol schema | 47726045290 | 36196e92cf7a44e46b26159b12d3f54b70668312705b2d0491a3dbb06d4bd972 | 32 | Actions creation to final update (00:59:45Z–01:00:17Z); schema, tests, regeneration, binding drift and report publication passed. |
| Native artwork | 47599994287 | 52e78c632cb3ff68d6d71ab8e8e54aa18d6aee6c69c944eb0c08809e548bb264 | 27 | Creation through completion including publication; passed |

| Protocol binding generation | 47724989339 | faaab1d5331bd49324c3a02be743a3bc96e9a6941e55475b291fcf41463f8c23 | 202 | Actions creation to completion (00:49:53Z–00:53:15Z); generation and binding publication passed. |