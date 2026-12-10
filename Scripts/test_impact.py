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
SET_CARD = re.compile(r"Server/src/main/java/com/visitor/sets/(?:base|token)/([A-Za-z0-9_]+)\.java")

# Explicit subsystem dependencies. Shared autoloads, themes, protocol and
# unclassified paths deliberately fall back to all suites.
CLIENT_IMPACT = (
    ("Client/src/Tutorial/", ("tutorial_flow",)),
    ("Client/assets/sound/", ("sound_effects",)),
    ("Client/src/GameBoard/", ("regression", "incremental_updates", "zone_movement", "card_ui_controls", "tutorial_flow", "touch_controls")),
    ("Client/src/Draft/", ("draft_builder", "socket_transport", "touch_controls")),
    ("Client/src/DeckBuilder/", ("deck_collection", "draft_builder", "touch_controls")),
    ("Client/src/MainMenu/", ("menu_and_assets", "touch_controls")),
    ("Client/tests/sound_effects.", ("sound_effects",)),
    ("Client/tests/tutorial_flow.", ("tutorial_flow",)),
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
DRAFT_TESTS = ("com.visitor.game.DraftAiTest", "com.visitor.server.GameServerDraftQueueTest")
DECK_TESTS = (
    "com.visitor.game.DeckTest",
    "com.visitor.game.CardCatalogTest",
    "com.visitor.sets.OmenCards001CatalogueRegressionTest",
    "com.visitor.server.GameServerLegalityTest",
)
CARD_BASELINE_TESTS = (
    "com.visitor.game.CardCatalogTest",
    "com.visitor.sets.OmenCards001CatalogueRegressionTest",
)
AI_TESTS = (
    "com.visitor.server.GameServerLegalityTest",
    "com.visitor.server.MatchSerializationTest",
)
TRANSFORM_TESTS = (
    "com.visitor.game.CardCatalogTest",
    "com.visitor.game.PendingTransformQueueTest",
    "com.visitor.game.PendingTransformTest",
    "com.visitor.game.TransformActivatedAbilityOwnershipTest",
    "com.visitor.game.TransformCatalogTest",
    "com.visitor.game.TransformCheckpointTransactionTest",
    "com.visitor.game.TransformCombatStateTest",
    "com.visitor.game.TransformDestinationFactoriesTest",
    "com.visitor.game.TransformEventMappingTest",
    "com.visitor.game.TransformFormDefinitionTest",
    "com.visitor.game.TransformFormMetadataTest",
    "com.visitor.game.TransformKeywordAndAttachmentTest",
    "com.visitor.game.TransformProgressTest",
    "com.visitor.game.TransformSourceOwnedDefinitionTest",
    "com.visitor.game.TransformTriggerOwnershipTest",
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
}

# Non-set main files that legitimately reference concrete card classes by name.
ALLOWED_NON_SET_CARD_REFS = {
    "TransformCatalog.java": TRANSFORM_TESTS,
    "Deck.java": DECK_TESTS,
    "AiPlayer.java": AI_TESTS,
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


def read_ledger(root, env):
    """Read the published ledger without checking out the reports branch."""
    import subprocess
    try:
        subprocess.run(["git", "fetch", "--no-tags", "--depth=1", "origin", "runner-reports"],
                       cwd=root, env=env, check=True, timeout=120, capture_output=True)
        data = subprocess.check_output(["git", "show", "FETCH_HEAD:Test Results.md"],
                                       cwd=root, env=env, timeout=30, stderr=subprocess.DEVNULL).decode()
        rows = {}
        for line in data.splitlines():
            cells = [v.strip() for v in line.strip("|").split("|")]
            if len(cells) in (5, 6) and re.fullmatch(r"[0-9a-f]{64}", cells[2]) and cells[3].isdigit():
                if cells[0] in rows:
                    return {}
                rows[cells[0]] = (cells[1], cells[2], cells[5] if len(cells) == 6 else None)
        return rows
    except (OSError, subprocess.SubprocessError, UnicodeError):
        return {}


def revision_changes(root, env):
    import subprocess
    cache = {}
    def changes(revision):
        if revision not in cache:
            try:
                subprocess.run(["git", "fetch", "--no-tags", "--depth=1", "origin", revision],
                               cwd=root, env=env, check=True, timeout=120, capture_output=True)
                data = subprocess.check_output(["git", "diff", "--name-only", "--no-renames", "-z", revision, "HEAD"],
                                               cwd=root, env=env, timeout=60, stderr=subprocess.DEVNULL)
                cache[revision] = [p for p in data.decode().split("\0") if p]
            except (OSError, subprocess.SubprocessError, UnicodeError):
                cache[revision] = None
        return cache[revision]
    return changes


DOC_ONLY = frozenset(('AGENTS.md', 'AGENTS_HISTORY.md', 'GOALS.md', 'GOALS_HISTORY.md', 'README.md'))


def is_non_runtime_meta(path):
    return (
        path in DOC_ONLY
        or (path.startswith("goals/") and path.endswith(".md"))
        or path.startswith(".agents/")
    )


def relevant_paths(paths):
    return [p for p in paths if not is_non_runtime_meta(p)]


def reusable(rows, key, changes, unaffected):
    status, revision = rows.get(key, ("missing", ""))
    if status != "passed":
        return False
    paths = changes(revision)
    if paths is None:
        return False
    paths = relevant_paths(paths)
    return not paths or unaffected(paths)


def result_aware_client(selected, rows, changes):
    return tuple(s for s in CLIENT if s in selected or not reusable(
        rows, "graphical:" + s, changes, lambda paths: s not in client_selection(paths)))


def result_aware_server(selected, rows, changes, root):
    if not selected:
        return []
    # A full baseline is needed to certify classes never individually published.
    status, revision = rows.get("server:full", ("missing", ""))
    if status != "passed" or any(v[0] != "passed" for k, v in rows.items() if k.startswith("server:")):
        return []
    paths = changes(revision)
    if paths is None:
        return []
    paths = server_relevant_paths(paths)
    if not paths:
        return selected
    impacted = server_selection(paths, root)
    return sorted(set(selected) | set(impacted)) if impacted else []


def result_aware_integration(scenario, rows, changes):
    if scenario not in ("draft", "ai"):
        return "full"
    if any(v[0] != "passed" for k, v in rows.items() if k.startswith("integration:")):
        return "full"
    return scenario if reusable(rows, "integration:full", changes,
        lambda paths: integration_selection(paths) == scenario) else "full"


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


def compatible_rows(rows, fingerprint):
    if not fingerprint:
        return {}
    return {k: (v[0], v[1]) for k, v in rows.items()
            if len(v) == 3 and v[2] == fingerprint}


def workflow_reusable(kind, rows, changes):
    """Conservative no-op gate: only known unrelated paths may be ignored."""
    def unrelated(path):
        if is_non_runtime_meta(path):
            return True
        if kind == "server":
            return server_unrelated(path)
        if kind == "integration":
            return path in ISOLATED_CLIENT_TESTS or path in (
                "Client/tests/regression.gd", "Client/tests/regression.tscn",
                "Client/tests/sound_effects.gd", "Client/tests/sound_effects.tscn",
                "Client/tests/tutorial_flow.gd", "Client/tests/tutorial_flow.tscn",
            ) or path.startswith("Server/src/test/")
        return False
    keys = (["graphical:" + s for s in CLIENT + ("import", "backend", "live_integration")]
            if kind == "graphical" else [kind + ":full"])
    if any(v[0] != "passed" for k, v in rows.items() if k.startswith(kind + ":")):
        return False
    return all(reusable(rows, k, changes, lambda paths: all(unrelated(p) for p in paths)) for k in keys)
