"""Conservative push-impact selectors. None means full coverage."""
import re
from pathlib import Path

CLIENT = ("regression", "sound_effects", "tutorial_flow", "incremental_updates",
          "zone_movement", "card_ui_controls", "draft_builder")
TEST = re.compile(r"Server/src/test/java/(com/visitor/(?:[A-Za-z0-9_]+/)*[A-Za-z0-9_]+Test)\.java")

def client_selection(paths):
    selected = set()
    for path in paths:
        if path.startswith("Client/src/Tutorial/"):
            selected.add("tutorial_flow")
        elif path.startswith("Client/assets/sound/"):
            selected.add("sound_effects")
        else:
            return CLIENT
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
