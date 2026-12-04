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
CLIENT_EXACT = {
    "Client/src/GlobalScripts/SoundEffects.gd": ("sound_effects", "regression", "tutorial_flow", "incremental_updates", "zone_movement", "card_ui_controls"),
}

def client_selection(paths):
    selected = set()
    for path in paths:
        suites = CLIENT_EXACT.get(path)
        if suites is None:
            suites = next((s for prefix, s in CLIENT_IMPACT if path.startswith(prefix)), None)
        if suites is None:
            return CLIENT
        selected.update(suites)
    return tuple(x for x in CLIENT if x in selected) or CLIENT

def server_selection(paths, root):
    selected = set()
    for path in paths:
        match = TEST.fullmatch(path)
        if not match or not (Path(root) / path).is_file():
            return []
        selected.add(match.group(1).replace("/", "."))
    return sorted(selected)


def integration_selection(paths):
    # Draft transport is isolated from constructed matchmaking; shared code is not.
    return "draft" if paths and all(p == "Client/src/Draft/DraftSocket.gd" for p in paths) else "full"
