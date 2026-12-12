"""Conservative push-impact selectors. None / empty server list means full coverage."""
import re
from pathlib import Path

CLIENT = (
    "regression",
    "menu_and_assets",
    "deck_collection",
    "socket_transport",
    "sound_effects",
    "tutorial_flow",
    "incremental_updates",
    "zone_movement",
    "card_ui_controls",
    "draft_builder",
    "touch_controls",
)
TEST = re.compile(r"Server/src/test/java/(com/visitor/(?:[A-Za-z0-9_]+/)*[A-Za-z0-9_]+Test)\.java")
SET_CARD = re.compile(r"Server/src/main/java/com/visitor/sets/(?:base|set2|token)/([A-Za-z0-9_]+)\.java")

# Explicit subsystem dependencies. Shared autoloads, themes, protocol and
# unclassified paths deliberately fall back to all suites.
CLIENT_IMPACT = (
    ("Client/src/Tutorial/", ("tutorial_flow",)),
    ("Client/assets/tutorial/", ("tutorial_flow",)),
    ("Client/assets/sound/", ("sound_effects",)),
    ("Client/assets/audio/", ("sound_effects",)),
    ("Client/assets/music/", ("sound_effects",)),
    ("Client/assets/shaders/", ("card_ui_controls", "deck_collection")),
    ("Client/assets/ui/emotes/", ("menu_and_assets", "card_ui_controls")),
    ("Client/assets/ui/runs/", ("menu_and_assets",)),
    ("Client/assets/ui/ranks/", ("menu_and_assets",)),
    ("Client/assets/ui/avatars/", ("menu_and_assets", "card_ui_controls")),
    ("Client/assets/ui/kit/", ("menu_and_assets", "deck_collection", "card_ui_controls")),
    ("Client/assets/ui/styles/", ("menu_and_assets", "deck_collection", "card_ui_controls")),
    ("Client/assets/ui/library/", ("menu_and_assets", "deck_collection", "card_ui_controls")),
    ("Client/assets/ui/omen_components/", ("menu_and_assets", "deck_collection", "card_ui_controls")),
    ("Client/assets/card-backs/", ("menu_and_assets", "deck_collection", "card_ui_controls")),
    ("Client/assets/card-components/", ("menu_and_assets", "deck_collection", "card_ui_controls")),
    ("Client/src/GameBoard/", ("regression", "incremental_updates", "zone_movement", "card_ui_controls", "tutorial_flow", "touch_controls")),
    ("Client/src/Draft/", ("draft_builder", "socket_transport", "touch_controls")),
    ("Client/src/DeckBuilder/", ("deck_collection", "draft_builder", "touch_controls")),
    ("Client/src/DeckSelect/", ("menu_and_assets", "deck_collection", "touch_controls")),
    ("Client/src/Auth/", ("menu_and_assets", "touch_controls")),
    ("Client/src/MainMenu/", ("menu_and_assets", "touch_controls")),
    ("Client/src/Profile/", ("menu_and_assets",)),
    ("Client/src/Replay/", ("menu_and_assets",)),
    ("Client/src/Runs/", ("menu_and_assets", "draft_builder", "touch_controls")),
    ("Client/src/Store/", ("menu_and_assets",)),
    ("Client/src/Startup/", ("menu_and_assets",)),
    ("Client/tests/sound_effects.", ("sound_effects",)),
    ("Client/tests/tutorial_flow.", ("tutorial_flow",)),
    ("Client/tests/OpsResilienceRegression.", ("menu_and_assets", "socket_transport")),
)
# Exact suite files are isolated; unknown test helpers remain shared.
ISOLATED_CLIENT_TESTS = {
    "Client/tests/suite_" + name + ".gd": (name,)
    for name in (
        "menu_and_assets",
        "deck_collection",
        "socket_transport",
        "incremental_updates",
        "zone_movement",
        "card_ui_controls",
        "draft_builder",
        "touch_controls",
    )
}
CLIENT_EXACT = {
    **ISOLATED_CLIENT_TESTS,
    "Client/tests/suite_tournament_runs.gd": ("menu_and_assets",),
    "Client/tests/suite_social_lobby.gd": ("menu_and_assets",),
    "Client/tests/suite_store.gd": ("menu_and_assets",),
    "Client/tests/suite_coherence.gd": ("menu_and_assets",),
    "Client/tests/suite_modes_001.gd": ("menu_and_assets",),
    "Client/tests/suite_auth_login.gd": ("menu_and_assets",),
    "Client/tests/suite_history_replay.gd": ("menu_and_assets",),
    "Client/tests/suite_bo3_sideboard.gd": ("deck_collection",),
    "Client/tests/suite_card_variants.gd": ("deck_collection",),
    "Client/tests/suite_deck_ux.gd": ("deck_collection",),
    "Client/tests/suite_board_ux.gd": ("card_ui_controls",),
    "Client/tests/suite_emotes.gd": ("card_ui_controls",),
    "Client/tests/suite_visual_fixes.gd": ("card_ui_controls",),
    "Client/src/Cards/ParallaxController.gd": ("deck_collection", "card_ui_controls", "touch_controls"),
    "Client/src/MainMenu/Bo3StateStore.gd": ("menu_and_assets", "deck_collection", "touch_controls"),
    "Client/src/MainMenu/RankedProfileSocket.gd": ("menu_and_assets", "socket_transport", "touch_controls"),
    "Client/src/DeckBuilder/CardVariantPickerModal.gd": ("menu_and_assets", "deck_collection", "draft_builder", "touch_controls"),
    "Client/src/GameBoard/RankedGameSocket.gd": ("regression", "menu_and_assets", "socket_transport", "tutorial_flow", "incremental_updates", "zone_movement", "card_ui_controls", "touch_controls"),
    "Client/src/GameBoard/EmoteOverlay.gd": ("regression", "menu_and_assets", "tutorial_flow", "incremental_updates", "zone_movement", "card_ui_controls", "touch_controls"),
    "Client/src/GameBoard/ActionLogDrawer.gd": ("regression", "menu_and_assets", "tutorial_flow", "incremental_updates", "zone_movement", "card_ui_controls", "touch_controls"),
    "Client/src/GlobalScripts/SoundEffects.gd": ("sound_effects", "regression", "tutorial_flow", "incremental_updates", "zone_movement", "card_ui_controls"),
    "Client/src/GameSocket.gd": ("regression", "socket_transport", "touch_controls"),
    "Client/src/ServerSocket.gd": ("socket_transport",),
    "Client/src/Draft/DraftSocket.gd": ("socket_transport",),
}


def client_selection(paths):
    original = list(paths)
    paths = relevant_paths(original)
    # Known documentation-only diffs have no direct suite impact. Empty or
    # unavailable push ranges retain the conservative full fallback.
    if original and not paths:
        return ()
    selected = set()
    for path in paths:
        suites = CLIENT_EXACT.get(path)
        if suites is None:
            suites = next((s for prefix, s in CLIENT_IMPACT if path.startswith(prefix)), None)
        if suites is None:
            return CLIENT
        selected.update(suites)
    return tuple(x for x in CLIENT if x in selected) or CLIENT


# Explicit subsystem production boundaries; shared engine/protocol classes retain full coverage.
DRAFT_TESTS = (
    "com.visitor.AiStrategyAndDraftTest",
    "com.visitor.game.DraftAiTest",
    "com.visitor.server.GameServerDraftQueueTest",
)
DECK_TESTS = (
    "com.visitor.game.DeckTest",
    "com.visitor.game.CardCatalogTest",
    "com.visitor.card.CardCatalogMetadataParityTest",
    "com.visitor.sets.OmenCards001CatalogueRegressionTest",
    "com.visitor.sets.OmenSet001Set2RegressionTest",
    "com.visitor.server.GameServerLegalityTest",
)
CARD_BASELINE_TESTS = (
    "com.visitor.game.CardCatalogTest",
    "com.visitor.card.CardCatalogMetadataParityTest",
    "com.visitor.sets.OmenCards001CatalogueRegressionTest",
    "com.visitor.sets.OmenSet001Set2RegressionTest",
)
AI_TESTS = (
    "com.visitor.AiSimulationHarnessTest",
    "com.visitor.AiStrategyAndDraftTest",
    "com.visitor.server.GameServerLegalityTest",
    "com.visitor.server.MatchSerializationTest",
)
TRANSFORM_TESTS = (
    "com.visitor.game.CardCatalogTest",
    "com.visitor.game.TransformCatalogTest",
    "com.visitor.game.TransformCombatStateTest",
    "com.visitor.game.TransformCoreModelTest",
    "com.visitor.game.TransformDestinationFactoriesTest",
    "com.visitor.game.TransformFormDefinitionTest",
    "com.visitor.game.TransformKeywordAndAttachmentTest",
    "com.visitor.game.TransformProgressTest",
    "com.visitor.game.parts.AllTransformPairsCheckpointRegressionTest",
    "com.visitor.game.parts.AllTransformPairsPriorityLifecycleTest",
    "com.visitor.game.parts.RestoreTransformProvenanceRegressionTest",
    "com.visitor.game.parts.TransformCheckpointCardTriggersTest",
    "com.visitor.game.parts.TransformCheckpointPriorityLifecycleTest",
    "com.visitor.game.parts.TransformCheckpointStateAndContractTest",
    "com.visitor.sets.OmenCards001CatalogueRegressionTest",
    "com.visitor.sets.OmenCards001CombatAndGraveyardRegressionTest",
    "com.visitor.sets.OmenCards001YellowAegisRegressionTest",
)
BO3_TESTS = (
    "com.visitor.server.Bo3SeriesAndSideboardTest",
    "com.visitor.server.MultiplayerResilienceOpsTest",
    "com.visitor.server.ConcurrencyAndLeakSoakTest",
)
RUNS_TESTS = (
    "com.visitor.server.TournamentRunsTest",
    "com.visitor.server.ConcurrencyAndLeakSoakTest",
)
EMOTE_TESTS = (
    "com.visitor.server.EmoteRelayAndRateLimitTest",
)
STORE_TESTS = (
    "com.visitor.store.CosmeticStoreTest",
    "com.visitor.DynamoDbPersistenceTest",
)
SOCIAL_TESTS = (
    "com.visitor.server.PrivateLobbyAndSpectatorTest",
    "com.visitor.server.ConcurrencyAndLeakSoakTest",
)
RANKED_TESTS = (
    "com.visitor.server.RankedMatchmakingTest",
)
OPS_SECURITY_TESTS = (
    "com.visitor.server.EndpointSecurityAndAuthTest",
    "com.visitor.server.AuthLoginAndOAuthTest",
    "com.visitor.server.MultiplayerResilienceOpsTest",
    "com.visitor.server.ConcurrencyAndLeakSoakTest",
)
OBSERVABILITY_TESTS = (
    "com.visitor.server.ServerObservabilityTest",
    "com.visitor.server.MultiplayerResilienceOpsTest",
)
TUTORIAL_TESTS = (
    "com.visitor.server.TutorialFlowTest",
)
DELTA_SYNC_TESTS = (
    "com.visitor.server.DeltaSyncProtocolTest",
)
PERSISTENCE_TESTS = (
    "com.visitor.DynamoDbPersistenceTest",
    "com.visitor.server.AuthLoginAndOAuthTest",
    "com.visitor.server.TournamentRunsTest",
    "com.visitor.store.CosmeticStoreTest",
    "com.visitor.server.RankedMatchmakingTest",
    "com.visitor.server.MultiplayerResilienceOpsTest",
)
SERVER_IMPACT = {
    "Server/src/main/java/com/visitor/game/DraftAi.java": DRAFT_TESTS,
    "Server/src/main/java/com/visitor/game/Draft.java": DRAFT_TESTS,
    "Server/src/main/java/com/visitor/server/DraftEndpoint.java": DRAFT_TESTS,
    "Server/src/main/java/com/visitor/game/Deck.java": DECK_TESTS,
    "Server/src/main/java/com/visitor/game/PendingTransform.java": TRANSFORM_TESTS,
    "Server/src/main/java/com/visitor/game/PendingTransformQueue.java": TRANSFORM_TESTS,
    "Server/src/main/java/com/visitor/game/TransformCatalog.java": TRANSFORM_TESTS,
    "Server/src/main/java/com/visitor/game/TransformCheckpointTransaction.java": TRANSFORM_TESTS,
    "Server/src/main/java/com/visitor/game/TransformFormDefinition.java": TRANSFORM_TESTS,
    "Server/src/main/java/com/visitor/game/TransformProgress.java": TRANSFORM_TESTS,
    "Server/src/main/java/com/visitor/game/Transforming.java": TRANSFORM_TESTS,
    "Server/src/main/java/com/visitor/card/CardFlavorCatalog.java": ("com.visitor.sets.OmenLore006RegressionTest",),
    "Server/src/main/java/com/visitor/card/CardVariantRegistry.java": ("com.visitor.card.CardVariantAndFoilTest",),
    "Server/src/main/java/com/visitor/game/Bo3SideboardValidator.java": BO3_TESTS,
    "Server/src/main/java/com/visitor/server/Bo3Series.java": BO3_TESTS,
    "Server/src/main/java/com/visitor/server/RunMatchmakingQueue.java": RUNS_TESTS,
    "Server/src/main/java/com/visitor/server/TournamentRunValidator.java": RUNS_TESTS,
    "Server/src/main/java/com/visitor/game/EmoteRegistry.java": EMOTE_TESTS,
    "Server/src/main/java/com/visitor/server/EmoteRateLimiter.java": EMOTE_TESTS,
    "Server/src/main/java/com/visitor/store/CosmeticCatalog.java": STORE_TESTS,
    "Server/src/main/java/com/visitor/store/CosmeticCategory.java": STORE_TESTS,
    "Server/src/main/java/com/visitor/store/CosmeticItem.java": STORE_TESTS,
    "Server/src/main/java/com/visitor/store/CosmeticStoreService.java": STORE_TESTS,
    "Server/src/main/java/com/visitor/store/CurrencyPurchaseProvider.java": STORE_TESTS,
    "Server/src/main/java/com/visitor/store/CurrencyRewardPolicy.java": STORE_TESTS,
    "Server/src/main/java/com/visitor/store/OfflineTestReceiptProvider.java": STORE_TESTS,
    "Server/src/main/java/com/visitor/store/PurchaseProvider.java": STORE_TESTS,
    "Server/src/main/java/com/visitor/store/ReceiptVerificationProvider.java": STORE_TESTS,
    "Server/src/main/java/com/visitor/store/StoreEntitlementPolicy.java": STORE_TESTS,
    "Server/src/main/java/com/visitor/server/PrivateLobbyManager.java": SOCIAL_TESTS,
    "Server/src/main/java/com/visitor/server/SpectatorEndpoint.java": SOCIAL_TESTS,
    "Server/src/main/java/com/visitor/server/RankedMatchmakingQueue.java": RANKED_TESTS,
    "Server/src/main/java/com/visitor/server/RankTier.java": RANKED_TESTS,
    "Server/src/main/java/com/visitor/server/RatingCalculator.java": RANKED_TESTS,
    "Server/src/main/java/com/visitor/server/IpConnectionLimiter.java": OPS_SECURITY_TESTS,
    "Server/src/main/java/com/visitor/server/QueueDodgeTracker.java": OPS_SECURITY_TESTS,
    "Server/src/main/java/com/visitor/server/PasswordHasher.java": OPS_SECURITY_TESTS,
    "Server/src/main/java/com/visitor/server/OAuthProviderRegistry.java": OPS_SECURITY_TESTS,
    "Server/src/main/java/com/visitor/server/OfflineMockOAuthProvider.java": OPS_SECURITY_TESTS,
    "Server/src/main/java/com/visitor/server/TokenBucketRateLimiter.java": OPS_SECURITY_TESTS,
    "Server/src/main/java/com/visitor/server/SessionRegistry.java": OPS_SECURITY_TESTS,
    "Server/src/main/java/com/visitor/server/HealthHandler.java": OBSERVABILITY_TESTS,
    "Server/src/main/java/com/visitor/server/HealthServlet.java": OBSERVABILITY_TESTS,
    "Server/src/main/java/com/visitor/server/ServerLogging.java": OBSERVABILITY_TESTS,
    "Server/src/main/java/com/visitor/game/tutorial/ScriptedTutorialOpponent.java": TUTORIAL_TESTS,
    "Server/src/main/java/com/visitor/game/tutorial/TutorialScenarioCatalog.java": TUTORIAL_TESTS,
    "Server/src/main/java/com/visitor/game/tutorial/TutorialSession.java": TUTORIAL_TESTS,
    "Server/src/main/java/com/visitor/game/tutorial/TutorialStepGuard.java": TUTORIAL_TESTS,
    "Server/src/main/java/com/visitor/game/tutorial/TutorialStep.java": TUTORIAL_TESTS,
    "Server/src/main/java/com/visitor/server/TutorialEndpoint.java": TUTORIAL_TESTS,
    "Server/src/main/java/com/visitor/game/GameStateDeltaBuilder.java": DELTA_SYNC_TESTS,
    "Server/src/main/java/com/visitor/persistence/AsyncMatchLogWriter.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/CosmeticPurchaseCommit.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/DeckRepository.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/DynamoDbDeckRepository.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/DynamoDbMatchLogRepository.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/DynamoDbPersistenceProvider.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/DynamoDbProfileRepository.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/DynamoDbReplayBlobStore.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/DynamoDbSessionRepository.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/DynamoDbTournamentRunRepository.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/InMemoryPersistenceProvider.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/MatchLogRepository.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/MatchRankDeltaRecord.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/MatchSummaryRecord.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/PersistenceConfig.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/PersistenceFactory.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/PersistenceProvider.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/PlayerProfileRecord.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/PlayerRankRecord.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/ProfileRepository.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/ReplayBlobStore.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/ReplayCodec.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/SavedDeckRecord.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/SessionRecord.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/SessionRepository.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/StoreTransactionRecord.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/TournamentRunRecord.java": PERSISTENCE_TESTS,
    "Server/src/main/java/com/visitor/persistence/TournamentRunRepository.java": PERSISTENCE_TESTS,
}

# Non-set main files that legitimately reference concrete card classes by name.
ALLOWED_NON_SET_CARD_REFS = {
    "TransformCatalog.java": TRANSFORM_TESTS,
    "Deck.java": DECK_TESTS,
    "AiPlayer.java": AI_TESTS,
    "CardFlavorCatalog.java": ("com.visitor.sets.OmenLore006RegressionTest",),
    "CardVariantRegistry.java": ("com.visitor.card.CardVariantAndFoilTest",),
}


def server_relevant_paths(paths):
    return [p for p in relevant_paths(paths) if not server_unrelated(p)]


SERVER_UNRELATED = ("Client/tests/", "Client/assets/", "Client/src/Tutorial/", "Website/", "Lore/", "goals/", ".agents/")
SERVER_UNRELATED_EXACT = frozenset((".github/workflows/pages.yml", ".github/workflows/website-validation.yml"))


def server_unrelated(path):
    return path.startswith(SERVER_UNRELATED) or path in SERVER_UNRELATED_EXACT


def _resolve_set_card_tests(card_class: str, root: Path):
    """Conservatively map a concrete card class under sets/base or sets/token to tests.

    Returns a set of fully-qualified JUnit test class names, or None to trigger
    full-suite fallback if the card is referenced by core engine code outside
    known card-registry/deck/AI boundaries.
    """
    main_root = root / "Server/src/main/java/com/visitor"
    test_root = root / "Server/src/test/java/com/visitor"
    if not main_root.is_dir() or not test_root.is_dir():
        return None

    card_pattern = re.compile(r"\b" + re.escape(card_class) + r"\b")
    selected = set(CARD_BASELINE_TESTS)
    related_symbols = {card_class}

    for main_file in main_root.rglob("*.java"):
        rel = main_file.relative_to(main_root).as_posix()
        try:
            text = main_file.read_text(encoding="utf-8", errors="replace")
        except OSError:
            return None
        if not card_pattern.search(text):
            continue
        if rel.startswith("sets/"):
            # 1-hop expansion: if another set card references this card/token,
            # include tests referencing that card too.
            related_symbols.add(main_file.stem)
        else:
            mapped = ALLOWED_NON_SET_CARD_REFS.get(main_file.name)
            if mapped is None:
                return None
            selected.update(mapped)

    sym_pattern = re.compile(r"\b(?:" + "|".join(re.escape(s) for s in sorted(related_symbols)) + r")\b")
    for test_file in test_root.rglob("*Test.java"):
        try:
            text = test_file.read_text(encoding="utf-8", errors="replace")
        except OSError:
            return None
        if sym_pattern.search(text):
            rel = test_file.relative_to(root / "Server/src/test/java").as_posix()
            selected.add(rel[:-5].replace("/", "."))

    return selected


def server_selection(paths, root):
    paths = server_relevant_paths(paths)
    root_path = Path(root)
    selected = set()
    for path in paths:
        if not (root_path / path).is_file():
            return []
        match = TEST.fullmatch(path)
        if match:
            selected.add(match.group(1).replace("/", "."))
        elif path in SERVER_IMPACT:
            selected.update(SERVER_IMPACT[path])
        else:
            card_match = SET_CARD.fullmatch(path)
            if card_match:
                resolved = _resolve_set_card_tests(card_match.group(1), root_path)
                if not resolved:
                    return []
                selected.update(resolved)
            else:
                return []
    for name in selected:
        if not (root_path / "Server/src/test/java" / (name.replace(".", "/") + ".java")).is_file():
            return []
    return sorted(selected)


DRAFT_INTEGRATION_PATHS = frozenset((
    "Client/src/Draft/DraftSocket.gd",
    "Server/src/main/java/com/visitor/game/Draft.java",
    "Server/src/main/java/com/visitor/game/DraftAi.java",
    "Server/src/main/java/com/visitor/server/DraftEndpoint.java",
))
AI_INTEGRATION_PATHS = frozenset((
    "Server/src/main/java/com/visitor/game/AiPlayer.java",
    "Server/src/main/java/com/visitor/game/AiStrategy.java",
    "Server/src/main/java/com/visitor/server/AiEndpoint.java",
    "Server/src/main/java/com/visitor/server/AiVsAiEndpoint.java",
))


def integration_selection(paths):
    paths = relevant_paths(paths)
    if not paths:
        return "full"
    # Draft transport/engine is isolated from constructed matchmaking.
    if all(p in DRAFT_INTEGRATION_PATHS for p in paths):
        return "draft"
    # AI endpoints/strategy are isolated from PvP and draft matchmaking.
    if all(p in AI_INTEGRATION_PATHS for p in paths):
        return "ai"
    return "full"


DOC_ONLY = frozenset(('AGENTS.md', 'AGENTS_HISTORY.md', 'GOALS.md', 'GOALS_HISTORY.md', 'README.md'))


def is_non_runtime_meta(path):
    return (
        path in DOC_ONLY
        or (path.startswith("goals/") and path.endswith(".md"))
        or (path.startswith("Guides/docs/") and path.endswith(".md"))
        or path.startswith(".agents/")
    )


def relevant_paths(paths):
    return [p for p in paths if not is_non_runtime_meta(p)]


def environment_fingerprint():
    """Fingerprint executable contents and platform; return None on inspection failure."""
    import hashlib
    import os
    import platform
    import shutil
    import subprocess
    digest = hashlib.sha256()
    digest.update(repr((platform.system(), platform.release(), platform.machine())).encode())
    try:
        for name, flag in (("java", "-version"), ("mvn", "--version"), ("godot", "--version"), ("python3", "--version"), ("protoc", "--version")):
            path = shutil.which(name)
            digest.update(name.encode())
            if not path:
                digest.update(b"missing")
                continue
            with open(path, "rb") as stream:
                for chunk in iter(lambda: stream.read(1048576), b""):
                    digest.update(chunk)
            output = subprocess.check_output([path, flag], stderr=subprocess.STDOUT, timeout=15)
            digest.update(output)
        for path in ("/etc/os-release", "/usr/lib/jvm/java-21-openjdk-amd64/release"):
            if os.path.isfile(path):
                digest.update(Path(path).read_bytes())
        return digest.hexdigest()
    except (OSError, subprocess.SubprocessError):
        return None
