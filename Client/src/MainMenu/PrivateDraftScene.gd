extends "res://src/Draft/Draft.gd"
## Private Draft scene bridge (OMEN-SOCIAL-001).
## Connects directly to an already-created private 2-player Draft table without
## entering the public P2DraftQueue.

const SocialStateStore = preload("res://src/MainMenu/SocialStateStore.gd")

func _connect_profile() -> void:
	var pending := SocialStateStore.consume_pending_private_draft()
	if not pending.is_empty() and pending.get("draft") != null:
		var draft_state = pending["draft"]
		var meta: Dictionary = pending.get("meta", {})
		var room_code := str(meta.get("room_code", ""))
		var bo3 := bool(meta.get("best_of_three", false))
		preload("res://src/MainMenu/Bo3StateStore.gd").set_match_format("bo3" if bo3 else "bo1")
		GS.queue_type = GS.Types.GameType.P2_DRAFT
		_on_draft_started(draft_state)
		if not room_code.is_empty():
			status_label.text = "Private Draft · Room %s" % room_code.to_upper()
		return
	super._connect_profile()
