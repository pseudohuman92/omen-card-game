extends RefCounted

const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")
const SocialStateStore = preload("res://src/MainMenu/SocialStateStore.gd")

static func format_result(state, won: bool, spectator: bool) -> String:
	if spectator:
		var winner = state.get_player().get_username() if won else state.get_opponent().get_username()
		if SocialStateStore.is_spectating():
			if Bo3StateStore.has_active_series():
				var s := Bo3StateStore.get_series_state()
				return "MATCH COMPLETE  (Bo3 · %d–%d)\n%s WINS\nClick Leave Spectate or press Escape." % [
					int(s.get("player_wins", 0)), int(s.get("opponent_wins", 0)), winner.to_upper()]
			return "MATCH COMPLETE\n%s WINS\nClick Leave Spectate or press Escape." % winner.to_upper()
		return "AI VS AI MATCH COMPLETE\n%s WINS\nPress Escape for options." % winner.to_upper()
	if Bo3StateStore.has_active_series():
		var s := Bo3StateStore.get_series_state()
		var pw := int(s.get("player_wins", 0))
		var ow := int(s.get("opponent_wins", 0))
		var title := "MATCH VICTORY" if won else "MATCH DEFEAT"
		return "%s  (Bo3 · %d–%d)\nPress Escape for options." % [title, pw, ow]
	return ("VICTORY" if won else "DEFEAT") + "\nPress Escape for options."

static func format_rank_delta(rank_update: Dictionary) -> Dictionary:
	if rank_update.is_empty():
		return {}
	var ladder_label := str(rank_update.get("ladder_label", "CONSTRUCTED RANK"))
	var old_rating := int(rank_update.get("old_rating", 1200))
	var new_rating := int(rank_update.get("new_rating", 1200))
	var delta := int(rank_update.get("delta", new_rating - old_rating))
	var sign_prefix := "+" if delta >= 0 else ""
	var old_tier := str(rank_update.get("old_tier", "Initiate"))
	var old_div := str(rank_update.get("old_division", ""))
	var new_tier := str(rank_update.get("new_tier", "Initiate"))
	var new_div := str(rank_update.get("new_division", ""))
	var old_badge := old_tier if old_div.is_empty() else "%s %s" % [old_tier, old_div]
	var new_badge := new_tier if new_div.is_empty() else "%s %s" % [new_tier, new_div]
	var promoted := bool(rank_update.get("promoted", false))
	var demoted := bool(rank_update.get("demoted", false))
	var notice := ""
	if promoted:
		notice = "PROMOTED  ·  %s -> %s" % [old_badge.to_upper(), new_badge.to_upper()]
	elif demoted:
		notice = "DEMOTED  ·  %s -> %s" % [old_badge.to_upper(), new_badge.to_upper()]
	return {
		"ladder_label": ladder_label,
		"tier_label": new_badge.to_upper(),
		"tier_name": new_tier,
		"rating_line": "%d  ->  %d  (%s%d MMR)" % [old_rating, new_rating, sign_prefix, delta],
		"delta": delta,
		"notice": notice,
		"promoted": promoted,
		"demoted": demoted,
	}
