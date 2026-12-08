# OMEN implementation goals

## Authority and maintenance

This is the current-state goal register. The complete preceding GOALS.md, including every historical milestone, verification note, decision, and deferred requirement, is preserved verbatim in [GOALS_HISTORY.md](GOALS_HISTORY.md). Consult that archive and [AGENTS.md](AGENTS.md) before changing a goal; the archive is evidence, not a competing current-status source. Approved catalogue and rules govern gameplay. Goal records do not expand implementation or deployment authorization.

After each verified milestone, update the active goal with the revision, report IDs, actual counts, remaining acceptance criteria, next coherent batch, and blockers. Never turn pending or stale verification into a pass. Maximize coherent authorized batches (normally 5–10+ related card classes for CARDS-001); retain pre-test review, guarded non-force publication, and no deployment.

## Execution order

**OMEN-CARDS-001 is the active implementation goal.** OMEN-ENGINE-001 is paused, not completed. Independent approved card batches may proceed; dependent mechanics must satisfy their prerequisites. PROTO-001 is complete; PROTO-002, REVEAL-001, replay, and AI goals retain their existing dependencies. Security is deferred and agent goals are cancelled. See the archived dependency roadmap for full sequencing and approval boundaries.

## Goal register

| Goal | Current status |
| --- | --- |
| OMEN-ENGINE-001 | Paused by user (P1) |
| OMEN-PROTO-001 | complete. All PROTO-001 acceptance criteria are verified at the revision above. Trans |
| OMEN-PROTO-002 | planned. Priority: unassigned; do not interrupt ENGINE-001. |
| OMEN-ENGINE-002 | planned. Priority: P1. |
| OMEN-REVEAL-001 | planned. Priority: unassigned; do not interrupt active ENGINE-001. |
| OMEN-CARD-TEST-001 | Proposed, not approved for implementation |
| OMEN-CARDS-001 | Active (P1) |
| OMEN-AI-001 | planned. Priority: P2. |
| OMEN-AI-002 | planned. Priority: unassigned; do not interrupt active ENGINE-001. |
| OMEN-ENGINE-003 | planned. Priority: P2. |
| OMEN-ART-001 | planned. Priority: unassigned; do not interrupt active ENGINE-001. |
| OMEN-INFRA-001 | planned. Priority: P3. |
| OMEN-SEC-001 | Deferred by user (P1) |
| OMEN-NET-001 | planned. Priority: P2. |
| OMEN-CLIENT-TOUCH-001 | planned. Scope: add touchscreen input support for mobile devices in the Godot client, |
| OMEN-CLIENT-001 | completed (headless regression baseline verified). |
| OMEN-CLIENT-002 | completed (scoped behavior-preserving cleanup; headless verified). Scope: client main |
| OMEN-CLIENT-003 | complete — approved scope verified; final independent visual inspection explicitly wa |
| OMEN-QA-001 | complete. Priority: P0. |
| OMEN-CLIENT-004 | planned. Priority: unassigned; do not interrupt ENGINE-001. |
| OMEN-AGENT-001 | Cancelled |
| OMEN-AGENT-002 | Cancelled |
| OMEN-CLIENT-CURSORS-001 | complete — automated graphical/integration acceptance verified and user confirmed all |
| OMEN-ART-QA-002 | Active (read-only QA) |

## OMEN-CARDS-001 — Active implementation (P1)

**Scope:** Complete the approved 257-card catalogue and 26 Transform pairs against authoritative card JSON, rules and implementation guide. Do not invent mechanics. Shared lifecycle work and card-specific tests must be batched coherently.

**Latest matching catalogue evidence:** run 47917749847, revision `52a964b9e8212cf9a6dde159a9b90b355e929c412112f6f1dc6c4930fa63da22`; passed: 257 records, 26 Transform pairs, 11 missing Java classes at the historical catalogue revision, 1 extra Java class, 257 artwork filename matches, 0 invalid Transform links. Latest matching integration run 47917749240 passed 120/120. Last full server report was 408/408 at preceding revision `2dc801f06f528fa567906595cb33b837edfa21858fcbbdd278ca740b27a5d1e4`; **not** a revision-matched server pass for the workflow-only HEAD.

**Missing classes:** `base.AbsoluteDominion`, `base.ChainReaction`, `base.EvolutionaryOverseer`, `base.LivingEcosystem`, `base.TheEndlessFuneral`, `base.TheFinalEvolution`, `base.TheGreatOffering`, `base.TheTheoryofEverything`, `base.TotalWar`.

**Extra class:** `base.SkyMarcher` (classification/removal requires review; do not delete solely from the inventory).

**Latest Command milestone:** Commit `027654a5eb3044c790220ac257010479c07841f328afed4e90907eacf65ddc8c` implements Aegis Commander Command 2 and Aegis High Commander cumulative Command 2/3 auras, removes obsolete Aegis Vigilance, and replaces a superseded Shield-aura assertion. Candidate server run `47930865918` and integration run `47930865875` passed. Earlier main run `47930159268` compiled 410 tests but failed one stale Shield-aura assertion; this was corrected. Main server run `47931429790` passed 410/410 tests, zero failures/errors/skips, with matching `runner-reports` evidence at `027654a5`; main integration run `47931429567` succeeded at the same revision (its latest published integration report still references `4d7d946f`, so do not claim report parity). The Command milestone is verified; no deployment. Catalogue coverage remains 11 missing classes (last catalogue run `47930159381` at prior revision `4d7d946f`). No deployment.

**Named counter protocol milestone:** Source revision `e7e5107c358200f2733525231d2ff5e7813dcc561bedf2f405e1ec1b48fbda55` changed server storage to `CounterMap<String>` and `CounterGroup` to `string name = 3`, retained `int32 count = 2`, and reserved field 1. Server run `47934379498` passed 411/411. CI-generated Godot bindings were published in `464e64a5f0a59d3adee9b9157623531b134ac44b2c37de09cb377d1644613f9a`; protocol schema run `47935171262` and integration run `47935171211` passed at that exact revision (120/120 checks). This milestone is verified. The 11 missing card classes remain outstanding.

**Verified Mobilize/Command milestone:** `d8f95ed0fcb3e2276c64b65ab96e1655d8fadf985ec25fa51429a5f475293b9c` was guarded non-force fast-forwarded to `main` from `0d1dcc54`. Revision-matched `runner-reports` server run `47945490885` passed 417/417 (zero failures, errors or skips); integration run `47945490911` passed 120/120 with zero failures. Mobilize selects distinct depleted allied units excluding the source, consumes suppression without incorrectly readying, preserves attack history and emits a source-attributed event only on successful readying. Leaving Play clears named counters. Directorate Headquarters and Logistics Coordinator implement their Command thresholds and allied effects with regression coverage. These two previously missing classes reduce the expected missing catalogue inventory from 11 to 9, pending a fresh catalogue audit. The original branch-run report-publication omission was corrected by workflow changes. No deployment.

**Next batch (verification pending):** Fresh catalogue run 47946001890 at d8f95ed0 passed: 257 records, 26 Transform pairs, 9 missing classes, 1 extra obsolete class, 257 artwork matches. Implemented first three independently actionable alternate-victory Assets (Absolute Dominion, The Theory of Everything, Total War), with end-turn win checks, Command/Forecast/attack/death event effects and three regression methods. Expected remaining missing classes: 6; full revision-matched verification pending. The other six depend on Transform/permanent-stat, sacrifice/activation/recursion or Action damage provenance; preserve a coherent follow-up batch and do not claim their implementation. No deployment.\n\n**Purple counter batch (verification pending):** Added The Endless Funeral and The Great Offering, preserving sacrifice-only event attribution, named ritual/soul counters, activated costs, discard-pile return, Forecast and end-turn alternate victory. Added two regression methods for opponent isolation, death-versus-sacrifice and counter clearing. Expected missing classes reduce from six to four; do not treat as verified until revision-matched CI.\n\n**Green Transform observer batch (verification pending):** Added Evolutionary Overseer (first allied Transform draw) and The Final Evolution (Transform permanent growth and three 7/7 transformed units alternate victory), plus printed metadata regression. Overseer's permanent Attack gain healing remains unimplemented pending a source-attributed permanent-stat event; do not mark its full behavior complete. Expected missing Java classes reduce from four to two, but behavioral acceptance remains open.\n\n**Permanent Attack/Green Asset batch (verification pending):** Added source-independent Permanent_Attack_Gained event emitted for positive persistent Attack on battlefield units; Evolutionary Overseer now heals another allied unit on this event. Added Living Ecosystem with allied death targeting and Green-five conditional Trample, plus a basic Attack event regression. Expected catalogue missing class count is one (Chain Reaction), but gameplay verification and richer death/Transform regression coverage remain pending.\n\n**Chain Reaction batch (verification pending):** Added Action_Unit_Killed attribution for noncombat lethal Action health damage, Chain Reaction damage and kill payoffs with Explosive Shot hand creation, and an attribution regression. Expected catalogue missing class count is zero; extra SkyMarcher remains to classify. Full lifecycle coverage (including shield-only damage, event ordering, Transform/victory and generated card play) and revision-matched CI remain pending; do not close CARDS-001.\n\n**Damage attribution correction (verification pending):** Damage events now retain a target Card snapshot as a fourth field so Chain Reaction observes actual Action damage even when lethal damage moves the target out of Play before event processing. Existing three-field Event.damage callers remain supported. Added event-snapshot regression; full shield/kill/Transform/victory acceptance remains open.\n\n**Runtime Chain Reaction regression batch (verification pending):** Added three real-engine tests for lethal Action damage and one generated Explosive Shot, fully absorbed Shield hits, opposing Action isolation and nonlethal Action damage. Expected server count increases from 427 to 430; revision-matched verification required. SkyMarcher is a legacy RED Evasive unit absent from the approved catalogue; retain pending explicit obsolete-class classification, not silently remove. Transform/victory threshold acceptance remains incomplete.\n\n**Lifecycle regression expansion (verification pending):** Added three real-engine regression methods for permanent Attack healing versus temporary/enemy gains, non-winning dominion/assault thresholds and exclusion of untransformed units from The Final Evolution victory. Existing Chain Reaction runtime tests and these additions require revision-matched CI. Positive victory and Transform identity/state checks, SkyMarcher disposition and final manual client acceptance remain open.\n\n**Regression fixture correction (verification pending):** Server run 47949219389 at 30b63451 ran 433 tests with one failure at CardLifecycleThresholdRegressionTest.java:19. The 1-Health Stormtrooper died from the setup hit, so it could not be wounded and healed. Give the fixture +0/+2 permanent Health before the 1-damage hit, retaining all healing and isolation assertions. Integration run 47949219563 succeeded, but its latest runner report must be checked for exact revision parity. Rerun server acceptance.\n\n**Positive victory callback batch (verification pending):** Added three real event-dispatch tests using a recording Game for exact controller-turn and 5 dominion, 25 assault and 20 soul counter alternate-victory thresholds. Tests preserve the production gameEnd contract while avoiding match shutdown in the fixture. Revision-matched server acceptance pending. Positive Blue-knowledge and transformed-unit victory, full Transform identity/state and manual client validation remain open.\n\n**Transform checkpoint identity regression (verification pending):** Extended the existing real-engine Evolutionary Incubator to The Progenitor checkpoint regression to assert same logical UUID, controller, Play zone, shared TransformProgress object and approved destination. This complements existing checkpoint and combat-state tests; it does not establish full 26-pair acceptance or persistence across every zone.\n\n**Blue-knowledge victory regression (verification pending):** Added real event-dispatch test requiring exactly 15 Blue knowledge and controller end-of-turn for The Theory of Everything, with negative 14-knowledge and opponent-turn checks. Positive transformed-unit victory, broad Transform persistence and final manual client validation remain open.\n\n**Positive transformed-unit victory regression (verification pending):** Added real source-owned Evolutionary Incubator to The Progenitor checkpoint transforms for three allied units and a controller-turn The Final Evolution victory assertion after each reaches 7 Attack/7 Health, with opponent-turn negative check. This is pending server CI and does not replace full 26-pair Transform identity/state verification.\n\n**All-pair Transform checkpoint regression (verification pending):** Added parameterized-by-catalogue real Game checkpoint loop over all 26 approved source/destination links, asserting replacement identity, controller, Play zone, shared TransformProgress and exact destination. This is pending CI and may expose card-specific Transform exceptions; do not claim success until verified. Other state preservation, generated-only restrictions and client acceptance remain open.\n\n**Following batch:** Diagnose all-pair CI results, correct failures and finish Transform/comprehensive generated-card acceptance. Preserve CI selectors, manual-only client and website validation, and no deployment.

### Open acceptance criteria

- [ ] Recalculate current catalogue coverage and classify missing, obsolete and generated-only implementations.
- [ ] Implement outstanding approved cards and verify against rules.
- [ ] Implement shared Transform lifecycle and all approved catalogue pairs (recalculate current pair count), following the current rules and implementation guide.
- [ ] Verify Transform identity, ownership/controller, zone, printed cost/knowledge, permanent and temporary modifiers, marked damage, spent shields, depletion and approved Asset-to-Unit readying exception, deployment history, combat assignments, legal attachments, intrinsic versus granted keywords, progress persistence and observation-window resets, trigger registration, continuous-effect recalculation, lethal checkpoints, generated-only restrictions, copies and persistence across zones. Emit only the approved Transform event.
- [ ] Add card-specific regression tests including Transform and alternate victories; verify shared Transform behavior across server, client and integration before closure.
- [ ] Synchronize server, client, catalogue and artwork references.
- [ ] Enforce approved implementation completeness in CI; report artwork separately.

## OMEN-ART-QA-002 — Active read-only audit

Native art tooling previously passed at run 47599994287 (revision `52e78c63`); comparison against real matching graphical captures remains outstanding. Keep artwork acceptance separate from Java card implementation and do not conflate artwork filenames with aesthetic approval. See archived goal for full findings.

## OMEN-ENGINE-001 — Paused

Do not resume without user direction. Preserve its invariant backlog, tests, verification history, and final server/client/integration acceptance requirements in the archive.

## Other goals

All completed, planned, deferred and cancelled goals retain their original scopes, checklists, evidence, prerequisites, and stop conditions in [GOALS_HISTORY.md](GOALS_HISTORY.md). Before resuming any such goal, restore its active acceptance criteria into this current-state register without silently changing authorization.
