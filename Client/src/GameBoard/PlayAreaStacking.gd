extends RefCounted
## Pure play-area card stacking helper (OMEN-BOARD-UX-001).
## Collapses identical play-area cards into a single SquareCard visual with an
## `x N` count badge, automatically splitting out any copy whose state diverges
## (depleted, damaged, buffed, attacking/blocking, targeted, or selected).

const ThemeManager = preload("res://src/Themes/ThemeManager.gd")
const BADGE_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold.ttf")

static func is_stackable_zone(zone_name: String) -> bool:
	return zone_name.ends_with("UnitArea") or zone_name.ends_with("AssetArea")

static func build_selection_context(game_state = null) -> Dictionary:
	var selected_single_map := {}
	for raw_id in SS.selected_single:
		var cid := str(raw_id)
		if not cid.is_empty():
			selected_single_map[cid] = true
	var selected_block_map := {}
	for blocker_id in SS.selected.keys():
		selected_block_map[str(blocker_id)] = true
		var pair = SS.selected[blocker_id]
		if pair is Array and pair.size() >= 2:
			if is_instance_valid(pair[0]) and pair[0].card != null:
				selected_block_map[str(pair[0].card.get_id())] = true
			if is_instance_valid(pair[1]) and pair[1].card != null:
				selected_block_map[str(pair[1].card.get_id())] = true
	var selecting_card_id := ""
	if is_instance_valid(SS.selecting_card) and SS.selecting_card.card != null:
		selecting_card_id = str(SS.selecting_card.card.get_id())
	var targetable_map := {}
	if SS.is_selecting():
		for tid in SS.selection_targets:
			var s := str(tid)
			if not s.is_empty():
				targetable_map[s] = true
	var stack_targeted_map := {}
	var state = game_state if game_state != null else GS.gameState
	if state != null:
		for stack_card in state.get_stack():
			if stack_card == null:
				continue
			for tid in stack_card.get_targets():
				var s := str(tid)
				if not s.is_empty():
					stack_targeted_map[s] = true
	return {
		"selected_single": selected_single_map,
		"selected_block": selected_block_map,
		"selecting_card_id": selecting_card_id,
		"is_selecting": SS.is_selecting(),
		"targetable": targetable_map,
		"stack_targeted": stack_targeted_map,
	}

static func stack_key_for_card(card, ctx: Dictionary) -> String:
	if card == null:
		return ""
	var cid := str(card.get_id())
	# Cards individually selected, participating in local block assignment,
	# actively targeted by the stack, or carrying their own target arrows must
	# always render as distinct cards so arrows and selections stay 1:1.
	var selected_single: Dictionary = ctx.get("selected_single", {})
	var selected_block: Dictionary = ctx.get("selected_block", {})
	var stack_targeted: Dictionary = ctx.get("stack_targeted", {})
	if selected_single.has(cid) or selected_block.has(cid) \
			or str(ctx.get("selecting_card_id", "")) == cid \
			or stack_targeted.has(cid) \
			or not card.get_targets().is_empty():
		return "unique:" + cid

	var combat = card.get_combat()
	var attack_target := ""
	var blocked_attacker := ""
	var combat_part := "no_combat"
	if combat != null:
		attack_target = str(combat.get_attackTarget())
		blocked_attacker = str(combat.get_blockedAttacker())
		# Attacking or blocking units always split out so combat lanes and arrows stay 1:1.
		if not attack_target.is_empty() or not blocked_attacker.is_empty():
			return "unique:" + cid
		var abilities: Array = []
		for ab in combat.get_combatAbilities():
			abilities.append(str(ab))
		abilities.sort()
		var block_targets: Array = []
		for bt in combat.get_possibleBlockTargets():
			block_targets.append(str(bt))
		block_targets.sort()
		var dmg_val := int(card.get_damagable().get_damage()) if (card.has_method("get_damagable") and card.get_damagable() != null and card.get_damagable().has_method("get_damage")) else 0
		combat_part = "a=%d|h=%d|s=%d|d=%d|dep=%s|ab=%s|bt=%s" % [
			int(combat.get_attack()),
			int(combat.get_health()),
			int(combat.get_shield()),
			dmg_val,
			"1" if combat.get_deploying() else "0",
			",".join(PackedStringArray(abilities)),
			",".join(PackedStringArray(block_targets)),
		]

	var counters: Array = []
	for cg in card.get_counters():
		counters.append("%s=%d" % [str(cg.get_name()), int(cg.get_count())])
	counters.sort()

	var kw_list: Array = []
	for kw in card.get_abilityKeywords():
		kw_list.append(str(kw))
	kw_list.sort()

	var num_kw: Array = []
	for nk in card.get_numberedKeywords():
		num_kw.append("%s=%d" % [str(nk.get_name()), int(nk.get_value())])
	num_kw.sort()

	var knowledge_parts: Array = []
	for kg in card.get_knowledgeCost():
		knowledge_parts.append("%d:%d" % [int(kg.get_knowledge()), int(kg.get_count())])
	knowledge_parts.sort()

	var types_list: Array = []
	for t in card.get_types():
		types_list.append(str(t))
	var subtypes_list: Array = []
	for st in card.get_subtypes():
		subtypes_list.append(str(st))

	var targetable_map: Dictionary = ctx.get("targetable", {})
	var is_targetable := "1" if (bool(ctx.get("is_selecting", false)) and targetable_map.has(cid)) else "0"
	var variant_id := str(card.get_art_variant_id()) if card.has_method("get_art_variant_id") else ""
	var foil_style := str(card.get_foil_style()) if card.has_method("get_foil_style") else ""
	var transformed := "1" if (card.has_method("get_transformed") and bool(card.get_transformed())) else "0"
	var delay_val := int(card.get_delay()) if card.has_method("get_delay") else 0
	var loyalty_val := int(card.get_loyalty()) if card.has_method("get_loyalty") else 0

	return "|".join(PackedStringArray([
		"name=" + str(card.get_name()),
		"set=" + str(card.get_set()),
		"cost=" + str(card.get_cost()),
		"desc=" + str(card.get_description()),
		"types=" + ",".join(PackedStringArray(types_list)),
		"sub=" + ",".join(PackedStringArray(subtypes_list)),
		"kn=" + ",".join(PackedStringArray(knowledge_parts)),
		"var=" + variant_id,
		"foil=" + foil_style,
		"tr=" + transformed,
		"dep=" + ("1" if card.get_depleted() else "0"),
		"del=%d" % delay_val,
		"loy=%d" % loyalty_val,
		"flags=%s%s%s%s%s" % [
			"1" if card.get_canPlay() else "0",
			"1" if card.get_canActivate() else "0",
			"1" if card.get_canAttack() else "0",
			"1" if card.get_canBlock() else "0",
			is_targetable,
		],
		"cnt=" + ",".join(PackedStringArray(counters)),
		"kw=" + ",".join(PackedStringArray(kw_list)),
		"nkw=" + ",".join(PackedStringArray(num_kw)),
		combat_part,
	]))

static func group_cards(cards: Array, ctx: Dictionary) -> Array:
	var groups: Array = []
	var by_key := {}
	for card in cards:
		if card == null:
			continue
		var key := stack_key_for_card(card, ctx)
		if by_key.has(key):
			var idx: int = int(by_key[key])
			var entry: Dictionary = groups[idx]
			entry["cards"].append(card)
			entry["ids"].append(str(card.get_id()))
			entry["count"] = entry["cards"].size()
		else:
			by_key[key] = groups.size()
			groups.append({
				"key": key,
				"representative": card,
				"cards": [card],
				"ids": [str(card.get_id())],
				"count": 1,
			})
	return groups

static func signature(cards: Array, ctx: Dictionary) -> Array:
	var groups := group_cards(cards, ctx)
	var sig: Array = []
	for entry in groups:
		var rep = entry["representative"]
		sig.append([
			str(entry["key"]),
			int(entry["count"]),
			rep.to_bytes() if rep != null else PackedByteArray(),
			entry["ids"].duplicate(),
		])
	return sig

static func apply_stack_badge(view: Control, count: int, card_ids: Array) -> void:
	if not is_instance_valid(view):
		return
	view.set_meta("stack_count", count)
	view.set_meta("stack_card_ids", card_ids.duplicate())
	var internal := view.find_child("InternalContainer", true, false) as Control
	if is_instance_valid(internal):
		internal.set_meta("stack_count", count)
		internal.set_meta("stack_card_ids", card_ids.duplicate())
	var card_image := view.find_child("CardImage", true, false) as Control
	if not is_instance_valid(card_image):
		return
	var badge := card_image.get_node_or_null("StackCountBadge") as PanelContainer
	if count <= 1:
		if is_instance_valid(badge):
			badge.visible = false
		return
	if not is_instance_valid(badge):
		badge = PanelContainer.new()
		badge.name = "StackCountBadge"
		badge.mouse_filter = Control.MOUSE_FILTER_IGNORE
		badge.z_index = 14
		badge.set_anchors_preset(Control.PRESET_BOTTOM_RIGHT)
		badge.offset_left = -54.0
		badge.offset_top = -56.0
		badge.offset_right = -4.0
		badge.offset_bottom = -28.0
		badge.add_theme_stylebox_override("panel", ThemeManager.make_textured_panel("badge_compact", Color(1.12, 0.96, 0.68, 0.98), 8.0, 2.0))
		var lbl := Label.new()
		lbl.name = "StackCountLabel"
		lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		lbl.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		lbl.mouse_filter = Control.MOUSE_FILTER_IGNORE
		lbl.add_theme_font_override("font", BADGE_FONT)
		lbl.add_theme_font_size_override("font_size", 18)
		lbl.add_theme_color_override("font_color", Color("#FFF6DF"))
		lbl.add_theme_color_override("font_outline_color", Color("#080A0C"))
		lbl.add_theme_constant_override("outline_size", 5)
		badge.add_child(lbl)
		card_image.add_child(badge)
	var count_lbl := badge.get_node_or_null("StackCountLabel") as Label
	if is_instance_valid(count_lbl):
		count_lbl.text = "x %d" % count
	badge.visible = true
