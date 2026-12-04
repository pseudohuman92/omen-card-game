extends RefCounted

static func format_result(state, won: bool, spectator: bool) -> String:
	if spectator:
		var winner = state.get_player().get_username() if won else state.get_opponent().get_username()
		return "AI VS AI MATCH COMPLETE\n%s WINS\nPress Escape for options." % winner.to_upper()
	return ("VICTORY" if won else "DEFEAT") + "\nPress Escape for options."
