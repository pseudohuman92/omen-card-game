extends Control

class_name Card
# Interactive card surface. The same script handles hand, battlefield, and
# discard contexts; the owning zone controls card size and presentation.
const BORDER_READY := Color("#4edfa7")
const BORDER_ATTACK := Color("#f16b61")
const BORDER_BLOCK := Color("#70b7f5")
const BORDER_SELECTED := Color("#e5d06d")
var card
var initial_size
var blocking = false
var blocked = false
var display = false
var hover = false
var _hover_lift
var _deferred_hover_exit = false
var _disable_hover_lift := false
var _in_player_hand := false
var _was_attacking := false
var _drag_source: WeakRef
var _drag_source_modulate := Color.WHITE

func _ready():
	_in_player_hand = find_parent("PlayerHand") != null
	var in_discard_pile = find_parent("PlayerDiscard") != null or find_parent("OpponentDiscard") != null
	var in_play = find_parent("PlayerUnitArea") != null or find_parent("OpponentUnitArea") != null \
		or find_parent("PlayerAssetArea") != null or find_parent("OpponentAssetArea") != null
	_disable_hover_lift = in_discard_pile or in_play or find_parent("OpponentHand") != null \
		or get_parent().has_method("_end_hover")
	if in_discard_pile:
		var card_root = get_parent()
		if card_root is Control:
			card_root.mouse_filter = Control.MOUSE_FILTER_PASS
		_set_mouse_filter_pass_through(self)
	_hover_lift = preload("res://src/Cards/HoverLift.gd").new(self)

func _set_mouse_filter_pass_through(node):
	if node is Control:
		node.mouse_filter = Control.MOUSE_FILTER_PASS
	for child in node.get_children():
		_set_mouse_filter_pass_through(child)

func get_hover_offset():
	return _hover_lift.offset() if _hover_lift != null else Vector2.ZERO

func _hide_drag_source():
	if find_parent("PlayerHand") == null:
		return
	var view = get_parent()
	_drag_source = weakref(view)
	_drag_source_modulate = view.modulate
	view.modulate = Color(view.modulate, 0.0)

func restore_drag_visual():
	if _drag_source != null:
		var view = _drag_source.get_ref()
		if is_instance_valid(view):
			view.modulate = _drag_source_modulate
	_drag_source = null

signal draw_target_arrows(block: bool)
signal remove_target_arrows(block: bool)

func setup(card=null, square=false):
	# Reset hover movement when combat moves a card into or out of attacking.
	var attacking_now: bool = card != null and card.get_combat() != null and not card.get_combat().get_attackTarget().is_empty()
	if attacking_now != _was_attacking:
		hover = false
		_deferred_hover_exit = false
		if _hover_lift != null:
			_hover_lift.reset()
	_was_attacking = attacking_now
	CS.setup_card(self, card)

func get_border_color():
	# Borders communicate legal choices and combat state from the current snapshot.
	if card:
		if SS.is_selecting():
			match GS.gameState.get_phase():
				GS.Types.Phase.ATTACK:
					if SS.selected_single.has(card.get_id()):
						return BORDER_ATTACK
					elif card.get_canAttack():
						return BORDER_READY

				GS.Types.Phase.BLOCK:
					if blocking:
						return BORDER_BLOCK
					elif blocked:
						return BORDER_SELECTED
					elif (!SS.selecting_card and card.get_canBlock()) \
					or SS.selection_targets.has(card.get_id()):
						return BORDER_READY

			if SS.selected_single.has(card.get_id()):
				return BORDER_SELECTED
			elif SS.selection_targets.has(card.get_id()):
				return BORDER_READY

		if !SS.is_selecting() and card.get_controller() == GS.playerId \
		and (card.get_canPlay() or card.get_canActivate()):
			return BORDER_READY

		if card.get_combat() and card.get_combat().get_attackTarget():
			return BORDER_ATTACK
		elif card.get_combat() and card.get_combat().get_blockedAttacker():
			return BORDER_BLOCK

	return Color.WHITE_SMOKE

func set_border_color(color):
		if not CS.SHOW_CARD_BORDERS:
			return
		var current = get_theme_stylebox("panel")
		if current is StyleBoxFlat and current.border_color == color:
			return
		var border = current.duplicate()
		border.set_border_color(color)
		if border is StyleBoxFlat:
			border.set_border_width_all(4 if color != Color.WHITE_SMOKE else 3)
		add_theme_stylebox_override("panel", border)

func _get_drag_data(_at_position):
	# Return the original card as drag data but hide its view without collapsing
	# the hand container's layout slot.
	if !card or GS.is_waiting or \
	SS.is_selecting() or \
	not (card.get_canPlay() or card.get_canStudy()):
		return null
	hover = false
	if _hover_lift != null:
		_hover_lift.reset()
	remove_target_arrows.emit(false)
	GS.is_dragging = true
	GS.dragged_card = self
	set_scale(Vector2(1,1))
	set_drag_preview(_build_drag_preview())
	_hide_drag_source()
	return self

func _build_drag_preview() -> Control:
	var copy = GS.CardScene.instantiate()
	if card:
		copy.setup(card)
		copy.find_child("InternalContainer").display = true
	var prev = Control.new()
	prev.add_child(copy)
	return prev

func _notification(what):
	if what == NOTIFICATION_DRAG_END and GS.dragged_card == self:
		GS.clear_drag()
		hover = false
		remove_target_arrows.emit(false)

func _on_mouse_entered():
	_deferred_hover_exit = false
	if !GS.is_dragging:
		if card and card.get_targets():
			for c in card.get_targets():
				GS.arrow_targets.append([card.get_id(), c])
			draw_target_arrows.emit(false)
		hover = true


func _on_mouse_exited():
	if not GS.is_dragging and get_parent().get_global_rect().has_point(get_global_mouse_position()):
		# Keep hover stable when lifting reveals the bottom strip of its slot.
		_deferred_hover_exit = true
		return
	_deferred_hover_exit = false
	if !GS.is_dragging:
		if (card and card.get_targets()):
			remove_target_arrows.emit(false)
		hover = false

func _process(delta):
	var targeting: bool = SS.is_targeting_board_object()
	var shape: int = CursorTheme.card_shape(card != null, display, GS.is_waiting, targeting,
		card != null and SS.selection_targets.has(card.get_id()),
		card != null and not SS.is_selecting() and (card.get_canPlay() or card.get_canStudy()),
		card != null and not SS.is_selecting() and card.get_canActivate())
	if mouse_default_cursor_shape != shape:
		mouse_default_cursor_shape = shape
	if card and SS.is_targeting_board_object():
		modulate = Color.WHITE if SS.selection_targets.has(card.get_id()) else SS.INVALID_TARGET_MODULATE
	elif modulate != Color.WHITE:
		modulate = Color.WHITE
	if _deferred_hover_exit and not get_parent().get_global_rect().has_point(get_global_mouse_position()) and not get_global_rect().has_point(get_global_mouse_position()):
		_on_mouse_exited()
	if _hover_lift != null:
		_hover_lift.update(delta, hover and not display and not GS.is_dragging and not _disable_hover_lift)
	if !display:
		set_border_color(get_border_color())


func _on_gui_input(event):
	if event is InputEventMouseButton:
		if Input.is_mouse_button_pressed(MOUSE_BUTTON_LEFT):
			if card:
				if SS.is_selecting():
					if (SS.selection_targets.has(card.get_id()) and GS.gameState.get_phase() != GS.Types.Phase.BLOCK) or \
					(GS.gameState.get_phase() == GS.Types.Phase.ATTACK and card.get_canAttack()):
						if SS.selected_single.has(card.get_id()):
							SS.selected_single.erase(card.get_id())
						else:
							SS.selected_single.append(card.get_id())
							SS.check_smart_select()

					elif GS.gameState.get_phase() == GS.Types.Phase.BLOCK :
						if !SS.selecting_card:
							if blocking:
								var cards = SS.selected[card.get_id()]
								SS.selected.erase(card.get_id())
								GS.block_arrow_targets.erase(card.get_id())
								blocking = false
								cards[1].blocked = false
								print ("Block arrow removed")
								print (GS.block_arrow_targets)
								remove_target_arrows.emit(true)
								draw_target_arrows.emit(true)
							elif !blocking and card.get_combat() \
							and card.get_combat().get_possibleBlockTargets():
								SS.selecting_card = self;
								SS.selection_targets = card.get_combat().get_possibleBlockTargets()
						else:
							if SS.selection_targets.has(card.get_id()) and !blocked:
								SS.selecting_card.blocking = true
								SS.selected[SS.selecting_card.card.get_id()] = [SS.selecting_card, self]
								GS.block_arrow_targets[SS.selecting_card.card.get_id()] = [SS.selecting_card.card.get_id(), card.get_id()]
								blocked = true
								SS.selecting_card = null
								SS.selection_targets = []
								print ("Block arrow added")
								print (GS.block_arrow_targets)
								remove_target_arrows.emit(true)
								draw_target_arrows.emit(true)
							elif SS.selecting_card == self:
								SS.selecting_card = null;
								SS.selection_targets = []

				elif GS.has_initiative() and card.get_canActivate():
					var activated_abilities = card.get_activateTargets()
					if activated_abilities.size() == 1:
						SS.process_selections(activated_abilities[0].get_targets(), card, GS.gameSocket.activate_card, SS.selection_type.ACTIVATE, activated_abilities[0].get_id())
					else:
						GS.popup_message = "Select an ability to activate."
						GS.ability_selection_popup = true
						for ability in activated_abilities:
							var c = GS.AbilityCardScene.instantiate()
							c.setup(card, false, ability)
							GS.popup_cards.append(c)
			var board = find_parent("GameBoard")
			if is_instance_valid(board) and bool(board.get("tutorial_mode")) and event.button_index == MOUSE_BUTTON_LEFT and event.pressed:
				var zone := ""
				if find_parent("PlayerHand"):
					zone = "PlayerHand"
				elif find_parent("OpponentHand"):
					zone = "OpponentHand"
				elif find_parent("PlayerUnitArea"):
					zone = "PlayerUnitArea"
				elif find_parent("OpponentUnitArea"):
					zone = "OpponentUnitArea"
				elif find_parent("Stack"):
					zone = "Stack"
				elif find_parent("PlayerDiscard"):
					zone = "PlayerDiscard"
				elif find_parent("OpponentDiscard"):
					zone = "OpponentDiscard"
				if not zone.is_empty():
					board.call("notify_tutorial_action", "card_click", {"card_id": card.get_id() if card else "", "zone": zone})
					accept_event()

		if event.button_index == MOUSE_BUTTON_RIGHT:
			if event.pressed and card:
				var root = find_parent("Card") as AspectRatioContainer
				GS.show_card_preview(card, false, root != null and is_equal_approx(root.ratio, 1.0))
			elif not event.pressed:
				GS.close_bigger_popup()
