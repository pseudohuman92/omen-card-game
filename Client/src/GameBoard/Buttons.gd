extends Button

# One script serves each named match action button. Visibility follows phase
# and selection state; presses route to either the game socket or SelectionState.

const SocialStateStore = preload("res://src/MainMenu/SocialStateStore.gd")

func _process(_delta):
	if GS.is_spectating_ai_match or SocialStateStore.is_spectating():
		set_visible(false)
		set_disabled(true)
		return
	var board = find_parent("GameBoard")
	set_disabled(GS.is_waiting or (name == "Pass" and is_instance_valid(board) and board.auto_pass_pending))
	match name:
		"Keep":
			set_visible(GS.gameState and GS.gameState.get_phase() == GS.Types.Phase.REDRAW)
		"Redraw":
			set_visible(GS.gameState and GS.gameState.get_phase() == GS.Types.Phase.REDRAW)
		"Pass":
			set_visible(GS.has_initiative() and not SS.is_selecting() and not GS.popup_cards)
		"Submit":
			set_visible(SS.is_selecting() and SS.selecting_for != SS.selection_type.KNOWLEDGE)
			text = "Skip Attack" if GS.gameState and GS.gameState.get_phase() == GS.Types.Phase.ATTACK and SS.selected_single.is_empty() else "Submit"
			set_disabled(GS.is_waiting or SS.selected_single.size() < SS.min_select \
			or (SS.max_select > -1 and SS.selected_single.size() > SS.max_select))
		"Cancel":
			set_visible((SS.is_selecting() and (SS.selecting_for == SS.selection_type.PLAY or SS.selecting_for == SS.selection_type.ACTIVATE)))
		"All Attack":
			set_visible(SS.is_selecting() and \
			GS.gameState.get_phase() == GS.Types.Phase.ATTACK)

func _on_pressed():
	# Submit completes an ordinary target group or a combat declaration, depending
	# on the current server phase.
	if disabled or GS.is_spectating_ai_match or SocialStateStore.is_spectating():
		return
	SFX.play(&"ui_cancel" if name == "Cancel" else &"ui_confirm")
	match name:
		"Keep":
			GS.gameSocket.keep()
		"Redraw":
			GS.gameSocket.redraw()
		"Pass":
			GS.gameSocket.pass_()
		"Submit":
			GS.clear_popup()
			if SS.select_from_type != null:
				GS.gameSocket.select_from()
			elif GS.gameState and GS.gameState.get_phase() == GS.Types.Phase.ATTACK:
				GS.gameSocket.select_attackers()
			elif GS.gameState and GS.gameState.get_phase() == GS.Types.Phase.BLOCK:
				GS.gameSocket.select_blockers()
			elif SS.selecting_for == SS.selection_type.PLAY or SS.selecting_for == SS.selection_type.ACTIVATE:
				SS.submit_selection()
			else:
				GS.gameSocket.select_from()
		"Cancel":
			SS.clear_selection_data()
			GS.clear_popup()
		"All Attack":
			SS.selected_single = []
			for c in GS.gameState.get_player().get_play():
				if c.get_canAttack():
					SS.selected_single.append(c.get_id())

