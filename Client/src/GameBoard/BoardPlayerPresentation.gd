extends RefCounted
## Synchronize player information without owning board controls or display cache.

static func sync_information(player, prefix, panels: Dictionary, values: Dictionary, find_node: Callable, set_text: Callable) -> void:
	set_text.call(prefix + "DeckSize", str(player.get_deckSize()) if player else "0")
	var panel = panels.get(prefix)
	var energy = [player.get_energy(), player.get_maxEnergy(), player.get_health()] if player else []
	if values.get(prefix + "Energy") != energy:
		find_node.call(prefix + "EnergyDisplay").update_player(player)
		values[prefix + "Energy"] = energy
	if is_instance_valid(panel):
		panel.update_player(player)
	var knowledge_pool = player.get_knowledgePool() if player else []
	var knowledge = []
	for group in knowledge_pool:
		knowledge.append([group.get_knowledge(), group.get_count()])
	if values.get(prefix + "Knowledge") != knowledge:
		find_node.call(prefix + "KnowledgeDisplay").update_pool(knowledge_pool)
		values[prefix + "Knowledge"] = knowledge
		if is_instance_valid(panel):
			panel.update_pool(knowledge_pool)


static func format_clock(time_msec: int) -> String:
	var total_seconds = ceili(float(maxi(0, time_msec)) / 1000.0)
	return "%02d:%02d" % [floori(float(total_seconds) / 60.0), total_seconds % 60]


static func remaining_clock(snapshot_msec: int, elapsed_msec: int, active: bool) -> int:
	return maxi(0, snapshot_msec - elapsed_msec) if active else snapshot_msec

static func sync_clocks(state, player_time: int, opponent_time: int, active_id: String, elapsed_msec: int, set_text: Callable) -> void:
	var player = state.get_player()
	var opponent = state.get_opponent()
	player_time = remaining_clock(player_time, elapsed_msec, player != null and active_id == player.get_id())
	opponent_time = remaining_clock(opponent_time, elapsed_msec, opponent != null and active_id == opponent.get_id())
	set_text.call("PlayerClock", format_clock(player_time))
	set_text.call("OpponentClock", format_clock(opponent_time))

static func set_text_if_changed(node_name, value, values: Dictionary, find_node: Callable) -> void:
	if values.get(node_name) != value:
		find_node.call(node_name).text = value
		values[node_name] = value
