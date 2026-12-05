"""Conservative push-impact selectors. None means full coverage."""
import re
from pathlib import Path

CLIENT = ("regression", "sound_effects", "tutorial_flow", "incremental_updates",
          "zone_movement", "card_ui_controls", "draft_builder")
TEST = re.compile(r"Server/src/test/java/(com/visitor/(?:[A-Za-z0-9_]+/)*[A-Za-z0-9_]+Test)\.java")

# Explicit subsystem dependencies. Shared autoloads, themes, protocol and
# unclassified paths deliberately fall back to all suites.
CLIENT_IMPACT = (
    ("Client/src/Tutorial/", ("tutorial_flow",)),
    ("Client/assets/sound/", ("sound_effects",)),
    ("Client/src/GameBoard/", ("regression", "incremental_updates", "zone_movement", "card_ui_controls", "tutorial_flow")),
    ("Client/src/Draft/", ("regression", "draft_builder")),
    ("Client/src/DeckBuilder/", ("regression", "draft_builder")),
    ("Client/src/MainMenu/", ("regression",)),
    ("Client/tests/sound_effects.", ("sound_effects",)),
    ("Client/tests/tutorial_flow.", ("tutorial_flow",)),
)
# Exact suite files are isolated; unknown test helpers remain shared.
ISOLATED_CLIENT_TESTS = {
    "Client/tests/suite_"+name+".gd": (name,)
    for name in ("incremental_updates", "zone_movement", "card_ui_controls", "draft_builder")
}
CLIENT_EXACT = {
    **ISOLATED_CLIENT_TESTS,
    "Client/src/GlobalScripts/SoundEffects.gd": ("sound_effects", "regression", "tutorial_flow", "incremental_updates", "zone_movement", "card_ui_controls"),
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

# Audited draft dependency boundary. DraftAi is used through Draft; Draft
# construction and endpoint lifecycle are also exercised by catalogue and
# serialization tests. Include indirect consumers, not only direct imports.
DRAFT_TESTS = (
    "com.visitor.game.CardCatalogTest",
    "com.visitor.game.DraftAiTest",
    "com.visitor.server.GameServerDraftQueueTest",
    "com.visitor.server.MatchSerializationTest",
)
SERVER_IMPACT = {
    "Server/src/main/java/com/visitor/game/DraftAi.java": DRAFT_TESTS,
    "Server/src/main/java/com/visitor/game/Draft.java": DRAFT_TESTS,
    "Server/src/main/java/com/visitor/server/DraftEndpoint.java": DRAFT_TESTS,
}

def server_relevant_paths(paths):
    return [p for p in relevant_paths(paths) if not server_unrelated(p)]

SERVER_UNRELATED = ("Client/tests/", "Client/assets/", "Client/src/Tutorial/", "Website/")
SERVER_UNRELATED_EXACT = frozenset((".github/workflows/pages.yml", ".github/workflows/website-validation.yml"))

def server_unrelated(path):
    return path.startswith(SERVER_UNRELATED) or path in SERVER_UNRELATED_EXACT


# Conservative static Java dependency analysis. This is deliberately not a Java
# parser: ambiguity, reflection, dynamic registrations, or missing files fail
# closed to the full suite (the empty selection sentinel).
JAVA_ROOT = Path("Server/src/main/java")
JAVA_TEST_ROOT = Path("Server/src/test/java")
JAVA_SOURCE = re.compile(r"Server/src/(?:main|test)/java/(com/visitor/(?:[A-Za-z0-9_]+/)*[A-Za-z0-9_]+)\.java$")
JAVA_PACKAGE = re.compile(r"(?m)^\s*package\s+([\w.]+)\s*;")
JAVA_IMPORT = re.compile(r"(?m)^\s*import\s+(?:static\s+)?([\w.*]+)\s*;")
JAVA_DECL = re.compile(r"\b(?:class|interface|enum|record)\s+([A-Za-z_]\w*)")
JAVA_DYNAMIC = re.compile(
    r"\b(?:Class\.forName|loadClass|getDeclaredMethod|getDeclaredField|"
    r"getMethod|getField|Method\.invoke|ServiceLoader|createCard|"
    r"register(?:Event|Trigger)|addEventChecker|addResolveEffect)\s*\("
)

def java_dependency_selection(paths, root):
    """Return affected test names, or None if static analysis is insufficient."""
    changed = set(paths)
    files = {}
    main = {}
    tests = {}
    root = Path(root)
    for directory, destination in ((JAVA_ROOT, main), (JAVA_TEST_ROOT, tests)):
        folder = root / directory
        if not folder.is_dir():
            return None
        for file in folder.rglob("*.java"):
            relative = file.relative_to(root).as_posix()
            match = JAVA_SOURCE.fullmatch(relative)
            if not match:
                return None
            try:
                source = file.read_text(encoding="utf-8")
            except (OSError, UnicodeError):
                return None
            package = JAVA_PACKAGE.search(source)
            declared = JAVA_DECL.search(source)
            if not package or not declared or file.stem != declared.group(1):
                return None
            name = package.group(1) + "." + file.stem
            if name in files:
                return None
            files[name] = (relative, source)
            destination[name] = relative
    if not tests:
        return None
    reverse = {name: set() for name in files}
    for name, (_, source) in files.items():
        package = name.rpartition(".")[0]
        imports = JAVA_IMPORT.findall(source)
        if any(value.endswith(".*") for value in imports):
            return None
        references = set()
        for imported in imports:
            if imported in files:
                references.add(imported)
            else:
                # Static imports can reference members; preserve their owner.
                parts = imported.split(".")
                for length in range(len(parts) - 1, 1, -1):
                    candidate = ".".join(parts[:length])
                    if candidate in files:
                        references.add(candidate)
                        break
        # Same-package references and inherited types are included by token.
        for candidate in files:
            if candidate == name:
                continue
            simple = candidate.rpartition(".")[2]
            if (candidate.startswith(package + ".") or candidate in references
                    or candidate in imports):
                if (re.search(r"\b" + re.escape(simple) + r"\b", source)
                        or candidate in source):
                    references.add(candidate)
        for dependency in references:
            reverse[dependency].add(name)
    changed_names = set()
    for path in changed:
        match = JAVA_SOURCE.fullmatch(path)
        if not match or not (root / path).is_file():
            return None
        name = match.group(1).replace("/", ".")
        if name not in files:
            return None
        changed_names.add(name)
    affected = set(changed_names)
    queue = list(changed_names)
    while queue:
        current = queue.pop()
        for dependent in reverse[current]:
            if dependent not in affected:
                affected.add(dependent)
                queue.append(dependent)
    # Reflective and dynamically registered card/effect paths cannot be
    # exhaustively resolved from lexical imports. Only explicitly audited
    # boundaries may be narrowed; other production changes use full coverage.
    if changed_names & set(main):
        return None
    # Unbounded reflective lookups anywhere in the test suite can name a
    # helper without a lexical edge. Do not omit those consumers.
    if any(JAVA_DYNAMIC.search(files[name][1]) for name in tests if name not in changed_names):
        return None
    # A changed test helper can be used indirectly through reflection or
    # registration. Never narrow when the affected graph contains such code.
    if any(JAVA_DYNAMIC.search(files[name][1]) for name in affected):
        return None
    selected = sorted(name for name in affected if name in tests and name.endswith("Test"))
    return selected or None


def server_selection(paths, root):
    paths = server_relevant_paths(paths)
    selected = set()
    for path in paths:
        if not (Path(root) / path).is_file():
            return []
        match = TEST.fullmatch(path)
        if match:
            selected.add(match.group(1).replace("/", "."))
        elif path in SERVER_IMPACT:
            selected.update(SERVER_IMPACT[path])
        elif JAVA_SOURCE.fullmatch(path):
            inferred = java_dependency_selection([path], root)
            if inferred is None:
                return []
            selected.update(inferred)
        else:
            return []
    for name in selected:
        if not (Path(root) / "Server/src/test/java" / (name.replace(".", "/") + ".java")).is_file():
            return []
    return sorted(selected)


def integration_selection(paths):
    paths = relevant_paths(paths)
    # Draft transport is isolated from constructed matchmaking; shared code is not.
    return "draft" if paths and all(p == "Client/src/Draft/DraftSocket.gd" for p in paths) else "full"


def read_ledger(root, env):
    """Read the published ledger without checking out the reports branch."""
    import subprocess
    try:
        subprocess.run(["git","fetch","--no-tags","--depth=1","origin","runner-reports"],
                       cwd=root, env=env, check=True, timeout=120, capture_output=True)
        data = subprocess.check_output(["git","show","FETCH_HEAD:Test Results.md"],
                                       cwd=root, env=env, timeout=30, stderr=subprocess.DEVNULL).decode()
        rows = {}
        for line in data.splitlines():
            cells = [v.strip() for v in line.strip("|").split("|")]
            if len(cells) in (5, 6) and re.fullmatch(r"[0-9a-f]{64}", cells[2]) and cells[3].isdigit():
                if cells[0] in rows:
                    return {}
                rows[cells[0]] = (cells[1], cells[2], cells[5] if len(cells)==6 else None)
        return rows
    except (OSError, subprocess.SubprocessError, UnicodeError):
        return {}

def revision_changes(root, env):
    import subprocess
    cache = {}
    def changes(revision):
        if revision not in cache:
            try:
                subprocess.run(["git","fetch","--no-tags","--depth=1","origin",revision],
                               cwd=root, env=env, check=True, timeout=120, capture_output=True)
                data = subprocess.check_output(["git","diff","--name-only","--no-renames","-z",revision,"HEAD"],
                                               cwd=root, env=env, timeout=60, stderr=subprocess.DEVNULL)
                cache[revision] = [p for p in data.decode().split("\0") if p]
            except (OSError, subprocess.SubprocessError, UnicodeError):
                cache[revision] = None
        return cache[revision]
    return changes

DOC_ONLY = frozenset(('AGENTS.md', 'AGENTS_TIMINGS.md', 'AGENTS_TIMING_HISTORY.md', 'GOALS.md', 'README.md'))

def relevant_paths(paths):
    return [p for p in paths if p not in DOC_ONLY]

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
        rows, "graphical:"+s, changes, lambda paths: s not in client_selection(paths)))

def result_aware_server(selected, rows, changes, root):
    if not selected:
        return []
    # A full baseline is needed to certify classes never individually published.
    status, revision = rows.get("server:full", ("missing", ""))
    if status != "passed" or any(v[0] != "passed" for k,v in rows.items() if k.startswith("server:")):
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
    if scenario != "draft":
        return "full"
    if any(v[0] != "passed" for k,v in rows.items() if k.startswith("integration:")):
        return "full"
    return "draft" if reusable(rows,"integration:full",changes,
        lambda paths: integration_selection(paths) == "draft") else "full"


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
        for name, flag in (("java","-version"),("mvn","--version"),("godot","--version"),("python3","--version"),("protoc","--version")):
            path = shutil.which(name)
            digest.update(name.encode())
            if not path:
                digest.update(b"missing")
                continue
            with open(path,"rb") as stream:
                for chunk in iter(lambda: stream.read(1048576),b""):
                    digest.update(chunk)
            output = subprocess.check_output([path,flag],stderr=subprocess.STDOUT,timeout=15)
            digest.update(output)
        for path in ("/etc/os-release","/usr/lib/jvm/java-21-openjdk-amd64/release"):
            if os.path.isfile(path):
                digest.update(Path(path).read_bytes())
        return digest.hexdigest()
    except (OSError,subprocess.SubprocessError):
        return None

def compatible_rows(rows, fingerprint):
    if not fingerprint:
        return {}
    return {k:(v[0],v[1]) for k,v in rows.items()
            if len(v)==3 and v[2]==fingerprint}


def workflow_reusable(kind, rows, changes):
    """Conservative no-op gate: only known unrelated paths may be ignored."""
    def unrelated(path):
        if path in DOC_ONLY:
            return True
        if kind == "server":
            return server_unrelated(path)
        if kind == "integration":
            return path in ISOLATED_CLIENT_TESTS or path in ("Client/tests/regression.gd", "Client/tests/regression.tscn",
                            "Client/tests/sound_effects.gd", "Client/tests/sound_effects.tscn",
                            "Client/tests/tutorial_flow.gd", "Client/tests/tutorial_flow.tscn") or path.startswith("Server/src/test/")
        return False
    keys = (["graphical:"+s for s in CLIENT+("import","backend","live_integration")]
            if kind == "graphical" else [kind+":full"])
    if any(v[0] != "passed" for k,v in rows.items() if k.startswith(kind+":")):
        return False
    return all(reusable(rows,k,changes,lambda paths: all(unrelated(p) for p in paths)) for k in keys)
