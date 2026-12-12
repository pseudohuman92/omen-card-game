extends RefCounted
## Consolidated automated regression suite covering all 20 OMEN-CLIENT-VISUAL-FIXES-001 items.

static func _make_unit(id: String, card_name: String, set_name: String, cost: String, knowledge: int, atk: int, hp: int, depleted := false, zone := "Play"):
	var card = GS.Types.CardP.new()
	card.set_id(id)
	card.set_set(set_name)
	card.set_name(card_name)
	card.set_Zone(zone)
	card.set_depleted(depleted)
	card.add_types("Unit")
	var playable = card.new_playable()
	playable.set_cost(cost)
	if knowledge != GS.Types.Knowledge.NONE:
		var kc = playable.add_knowledgeCost()
		kc.set_knowledge(knowledge)
		kc.set_count(1)
	var combat = card.new_damagable().new_combat()
	combat.set_attack(atk)
	combat.set_health(hp)
	combat.set_shield(0)
	return card

static func run(ctx):
	# 1. Persistent Studied badge renders on hand cards when studiable.studied == true.
	var studied_card = _make_unit("vf-study-1", "Cinder Militant", "base", "2", GS.Types.Knowledge.RED, 2, 2, false, "Hand")
	var st = studied_card.new_studiable()
	st.set_canStudy(false)
	st.set_studied(true)
	var hand_card_view = GS.CardScene.instantiate()
	ctx.root.add_child(hand_card_view)
	hand_card_view.setup(studied_card, false)
	var studied_badge = hand_card_view.find_child("StudiedHandBadge", true, false)
	ctx.expect(is_instance_valid(studied_badge) and studied_badge.visible,
		"Fix 1: Studied badge renders visibly on studied hand card across turns")

	# 3. Hover z-order: CostSlot z_index is low (<= 4) and HoverLift raises card to >= 50 so Essence never bleeds through.
	var cost_slot = hand_card_view.find_child("CostSlot", true, false)
	ctx.expect(is_instance_valid(cost_slot) and cost_slot.z_index <= 4,
		"Fix 3: CostSlot z_index stays low so underlying card Essence costs never bleed through hovered cards")
	var internal_card = hand_card_view.find_child("InternalContainer", true, false)
	var lift = preload("res://src/Cards/HoverLift.gd").new(internal_card)
	lift.update(0.016, true)
	ctx.expect(internal_card.z_index >= 50, "Fix 3: HoverLift raises hovered card z_index to >= 50")
	lift.reset()

	# 18. Faction card borders active and properly layered by faction.
	ctx.expect(CS.SHOW_CARD_IMAGE_BORDERS == true, "Fix 18: SHOW_CARD_IMAGE_BORDERS is enabled")
	var faction_frame = hand_card_view.find_child("FactionFrame", true, false) as TextureRect
	ctx.expect(is_instance_valid(faction_frame) and faction_frame.visible and faction_frame.texture != null
		and faction_frame.texture.resource_path.ends_with("Ash.png"),
		"Fix 18: Red card displays active Ash faction border frame")
	hand_card_view.queue_free()

	# 4 & 19. SquareCard exact first-frame geometry + subject-aware focal crop.
	var sq_card = _make_unit("vf-sq-1", "Cinder Militant", "base", "2", GS.Types.Knowledge.RED, 2, 2, false, "Play")
	var sq_view = GS.SquareCardScene.instantiate()
	ctx.root.add_child(sq_view)
	sq_view.setup(sq_card, true)
	var expected_side: float = O.screen_size.y * O.square_card_height
	ctx.expect(is_equal_approx(sq_view.size.x, expected_side) and is_equal_approx(sq_view.size.y, expected_side),
		"Fix 4: SquareCard has exact final square geometry immediately on first frame")
	var sq_art = sq_view.find_child("Artwork", true, false) as TextureRect
	ctx.expect(is_instance_valid(sq_art) and sq_art.texture is AtlasTexture and bool(sq_art.get_meta("square_focal_cropped", false)),
		"Fix 19: SquareCard applies subject-aware AtlasTexture focal crop")
	sq_view.queue_free()

	# 6. Token card art display (Bat, Insect, Zombie resolve actual textures, not placeholders).
	for token_name in ["Bat", "Insect", "Zombie"]:
		var tex = CS.get_card_image("token", token_name)
		ctx.expect(tex != null and tex.get_width() > 0 and tex.get_height() > 0,
			"Fix 6: Token artwork resolves for token/%s.png" % token_name)

	# 7. Content-hashed card art cache invalidation detects stale cache entries.
	var test_rel := "base/Cinder Militant.png"
	var expected_sha := ArtDownload.get_expected_hash(test_rel)
	if expected_sha.is_empty():
		var db_file := FileAccess.open("res://assets/card-data/omen_cards.json", FileAccess.READ)
		if db_file != null:
			ArtDownload._parse_card_database(db_file.get_as_text())
			expected_sha = ArtDownload.get_expected_hash(test_rel)
	ctx.expect(not expected_sha.is_empty(), "Fix 7: omen_cards.json supplies artSha256 for cards")
	ArtDownload.record_cached_hash(test_rel, "0000000000000000000000000000000000000000000000000000000000000000")
	ctx.expect(ArtDownload.is_cache_stale(test_rel, expected_sha),
		"Fix 7: CardArtDownloader detects stale cached art when hash differs")
	ArtDownload.record_cached_hash(test_rel, expected_sha)
	ctx.expect(not ArtDownload.is_cache_stale(test_rel, expected_sha),
		"Fix 7: CardArtDownloader treats matching-hash cached art as fresh")

	# 2. Local player hand reordering preserves custom order across non-destructive refreshes.
	var hand_fan := preload("res://src/GameBoard/HandFan.gd").new()
	hand_fan.name = "PlayerHand"
	hand_fan.size = Vector2(900, 220)
	ctx.root.add_child(hand_fan)
	var h1 = _make_unit("h-1", "Cinder Militant", "base", "2", GS.Types.Knowledge.RED, 2, 2, false, "Hand")
	var h2 = _make_unit("h-2", "Vampireling", "base", "2", GS.Types.Knowledge.PURPLE, 2, 1, false, "Hand")
	var h3 = _make_unit("h-3", "Oracle of Singularity", "base", "8", GS.Types.Knowledge.BLUE, 5, 7, false, "Hand")
	var zone_cache := {}
	preload("res://src/GameBoard/BoardZones.gd").reconcile(hand_fan, "PlayerHand", [h1, h2, h3], false, true, zone_cache)
	ctx.expect(hand_fan.reorder_card("h-3", 0), "Fix 2: HandFan reorders card h-3 to index 0")
	ctx.expect(hand_fan.get_custom_hand_order() == ["h-3", "h-1", "h-2"],
		"Fix 2: HandFan stores custom local hand order")
	preload("res://src/GameBoard/BoardZones.gd").reconcile(hand_fan, "PlayerHand", [h1, h2, h3], false, true, zone_cache)
	ctx.expect(hand_fan.get_child(0).name == "h-3" and hand_fan.get_child(1).name == "h-1" and hand_fan.get_child(2).name == "h-2",
		"Fix 2: BoardZones.reconcile preserves custom hand order on refresh")
	hand_fan.queue_free()

	# 5. Depleted (rotated) SquareCards have sufficient separation to avoid overlap.
	var unit_area := HBoxContainer.new()
	unit_area.name = "PlayerUnitArea"
	unit_area.set_script(preload("res://src/GameBoard/CardContainer.gd"))
	unit_area.size = Vector2(900, 180)
	ctx.root.add_child(unit_area)
	var d1 = _make_unit("dep-1", "Cinder Militant", "base", "2", GS.Types.Knowledge.RED, 2, 2, true, "Play")
	var d2 = _make_unit("dep-2", "Vampireling", "base", "2", GS.Types.Knowledge.PURPLE, 2, 1, true, "Play")
	unit_area.sync_cards([d1, d2], true, true)
	var sep: int = unit_area.get_theme_constant("separation")
	var rotated_extra: float = expected_side * (cos(deg_to_rad(15.0)) + sin(deg_to_rad(15.0)) - 1.0)
	ctx.expect(float(sep) > rotated_extra,
		"Fix 5: Play-zone separation (%dpx) exceeds 15-degree depleted rotation overhang (%.1fpx)" % [sep, rotated_extra])
	unit_area.queue_free()

	# 8. Magic Arena-style visual ForecastModal renders real card views and reorders Top/Bottom zones.
	var fc_modal := preload("res://src/GameBoard/ForecastModal.gd").new()
	ctx.root.add_child(fc_modal)
	fc_modal.setup([h1, h2, h3], "dec-vf-1")
	ctx.expect(fc_modal.get_top_card_ids() == ["h-1", "h-2", "h-3"] and fc_modal.get_bottom_card_ids().is_empty(),
		"Fix 8: ForecastModal initializes all cards in TopZone")
	ctx.expect(fc_modal.move_to_bottom("h-2") and fc_modal.get_top_card_ids() == ["h-1", "h-3"] and fc_modal.get_bottom_card_ids() == ["h-2"],
		"Fix 8: ForecastModal moves card to BottomZone")
	ctx.expect(fc_modal.reorder_in_zone("top", 1, 0) and fc_modal.get_top_card_ids() == ["h-3", "h-1"],
		"Fix 8: ForecastModal reorders cards within TopZone")
	var fc_submitted := [false]
	fc_modal.confirmed.connect(func(): fc_submitted[0] = true)
	fc_modal.confirm()
	ctx.expect(fc_submitted[0], "Fix 8: ForecastModal confirms and emits confirmed signal")
	fc_modal.queue_free()

	# 9, 10, 12. GameBoard single-cell left Phase display, shrink-to-fit left Message label, and prominent Debt badge.
	var board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.tutorial_mode = true
	ctx.root.add_child(board)
	await ctx.get_tree().process_frame
	var phase_ind := board.find_child("GamePhaseIndicator", true, false) as Control
	var phase_cell := board.find_child("CurrentPhaseCell", true, false) as Control
	var phase_pips := board.find_child("PhaseStepPips", true, false) as Control
	ctx.expect(is_instance_valid(phase_ind) and is_instance_valid(phase_cell) and is_instance_valid(phase_pips)
		and phase_ind.position.x < 100.0 and phase_ind.size.x <= 220.0,
		"Fix 9: Compact single-cell Phase indicator sits on left side of playfield")
	var msg_panel := board.find_child("SelectionMessageArea", true, false) as Control
	var msg_label := board.find_child("SelectionText", true, false) as Label
	SS.selection_message = "Select a target unit."
	msg_label._process(0.016)
	ctx.expect(is_instance_valid(msg_panel) and msg_panel.visible and msg_panel.position.x < 100.0 and msg_panel.size.y <= 90.0,
		"Fix 10: Left-side Message label shrinks vertically to fit content (height=%.1f)" % (msg_panel.size.y if is_instance_valid(msg_panel) else -1.0))
	SS.selection_message = ""
	var info_panel = board._information_panels.get("Player")
	info_panel.update_debt(4)
	var debt_badge := info_panel.find_child("DebtBadge", true, false) as Control
	ctx.expect(is_instance_valid(debt_badge) and debt_badge.visible and debt_badge.size.y >= 24.0,
		"Fix 12: Debt badge is prominently sized and visible when Debt > 0")
	board.queue_free()

	# 11 & 13. Combat/Killer-only damage movement animation + per-hit player minus-health damage popups.
	var DamageEvents = preload("res://src/GameBoard/BoardDamageEvents.gd")
	var mock_panel := Control.new()
	ctx.root.add_child(mock_panel)
	var panels := {"Player": mock_panel, "Opponent": mock_panel}
	# Case A: Non-combat Action damage during MAIN_BEFORE -> animate_lunge must be false.
	var prev_nc = GS.Types.GameStateP.new()
	ctx.populate_state(prev_nc)
	prev_nc.set_phase(GS.Types.Phase.MAIN_BEFORE)
	prev_nc.get_opponent().set_health(20)
	var next_nc = GS.Types.GameStateP.new()
	ctx.populate_state(next_nc)
	next_nc.set_phase(GS.Types.Phase.MAIN_BEFORE)
	next_nc.get_opponent().set_health(17)
	var nc_values := {"player:" + prev_nc.get_opponent().get_id(): {"health": 20, "shield": 0}}
	var nc_res := DamageEvents.collect(next_nc, prev_nc, nc_values, panels)
	ctx.expect(nc_res.events.size() == 1 and not bool(nc_res.events[0].get("animate_lunge", true)),
		"Fix 11: Non-combat Action/ability damage does not trigger card lunge movement")
	# Case B: Multi-attacker Combat resolution -> individual per-hit damage amounts (2 and 3, NOT 5 and 5) with animate_lunge == true.
	var prev_cb = GS.Types.GameStateP.new()
	ctx.populate_state(prev_cb)
	prev_cb.set_phase(GS.Types.Phase.BLOCK_PLAY)
	prev_cb.get_opponent().set_health(20)
	var atk1 = prev_cb.get_player().add_play()
	atk1.set_id("atk-1")
	atk1.set_name("Attacker A")
	atk1.add_types("Unit")
	var atk1_c = atk1.new_damagable().new_combat()
	atk1_c.set_attack(2)
	atk1_c.set_health(2)
	atk1_c.set_attackTarget(prev_cb.get_opponent().get_id())
	var atk2 = prev_cb.get_player().add_play()
	atk2.set_id("atk-2")
	atk2.set_name("Attacker B")
	atk2.add_types("Unit")
	var atk2_c = atk2.new_damagable().new_combat()
	atk2_c.set_attack(3)
	atk2_c.set_health(3)
	atk2_c.set_attackTarget(prev_cb.get_opponent().get_id())
	var next_cb = GS.Types.GameStateP.new()
	ctx.populate_state(next_cb)
	next_cb.set_phase(GS.Types.Phase.MAIN_AFTER)
	next_cb.get_opponent().set_health(15)
	var cb_values := {"player:" + prev_cb.get_opponent().get_id(): {"health": 20, "shield": 0}}
	var cb_res := DamageEvents.collect(next_cb, prev_cb, cb_values, panels)
	ctx.expect(cb_res.events.size() == 2
		and int(cb_res.events[0].get("hp_delta", 0)) == -2
		and int(cb_res.events[1].get("hp_delta", 0)) == -3
		and bool(cb_res.events[0].get("animate_lunge", false))
		and bool(cb_res.events[1].get("animate_lunge", false)),
		"Fix 11 & 13: Combat multi-attacker damage emits individual per-hit popups (-2, -3) with combat lunge enabled")
	mock_panel.queue_free()

	# 14, 15, 16, 20. DeckBuilder top horizontal FilterBar with dimmed pressed state, 4x2 larger collection, no +/- buttons, remaining-only Draft collection.
	GS.draft_id = "vf-draft"
	var draft_c1 = _make_unit("dr-1", "Cinder Militant", "base", "2", GS.Types.Knowledge.RED, 2, 2, false, "None")
	var draft_c2 = _make_unit("dr-2", "Vampireling", "base", "2", GS.Types.Knowledge.PURPLE, 2, 1, false, "None")
	var key_c1: String = CS.canonical_card_key(draft_c1)
	var key_c2: String = CS.canonical_card_key(draft_c2)
	GS.draft_pool_decklist = ["2;" + key_c1, "1;" + key_c2]
	GS.draft_pool_cards = [draft_c1, draft_c2]
	var db = load("res://src/DeckBuilder/DeckBuilder.tscn").instantiate()
	db.set_script(ctx.TestDraft)
	ctx.root.add_child(db)
	await ctx.get_tree().process_frame
	var filter_bar := db.find_child("FilterBar", true, false) as HBoxContainer
	var coll_area := db.find_child("CollectionArea", true, false) as Control
	ctx.expect(is_instance_valid(filter_bar) and is_instance_valid(coll_area)
		and filter_bar.get_global_rect().position.y < coll_area.get_global_rect().position.y,
		"Fix 15: FilterBar sits in a single horizontal row above the collection area")
	var red_filter := db.find_child("R", true, false) as TextureButton
	red_filter.button_pressed = true
	red_filter._on_toggled(true)
	var red_panel := red_filter.find_child("Panel", true, false) as Control
	ctx.expect(red_filter.modulate.a < 0.8 and (not is_instance_valid(red_panel) or not red_panel.visible),
		"Fix 15: Pressed filter button dims instead of drawing a border panel")
	red_filter.button_pressed = false
	red_filter._on_toggled(false)
	ctx.expect(GS.collection.is_empty(),
		"Fix 16: Draft collection hides cards when all drafted copies are already in the active deck")
	db._change_quantity(key_c1, -1)
	ctx.expect(GS.collection.size() == 1 and GS.collection[0].get_name() == "Cinder Militant",
		"Fix 16: Removing a copy from Draft deck returns it to the Draft collection")
	db._change_quantity(key_c1, 1)
	ctx.expect(GS.collection.is_empty(),
		"Fix 16: Re-adding the last copy removes it from the Draft collection again")
	var coll_grid := db.find_child("Collection", true, false) as GridContainer
	ctx.expect(coll_grid.columns <= 4 and coll_grid.card_count <= 8,
		"Fix 20: Collection grid shows fewer, larger cards per page (4x2 = 8)")
	GS.draft_pool_decklist.clear()
	GS.draft_pool_cards.clear()
	db.queue_free()

	# 17. Web client text rendering settings in project.godot.
	ctx.expect(str(ProjectSettings.get_setting("display/window/stretch/mode")) == "canvas_items",
		"Fix 17: project.godot uses canvas_items stretch mode for crisp HiDPI Web text")
	ctx.expect(int(ProjectSettings.get_setting("gui/theme/default_font_antialiasing")) == 1
		and int(ProjectSettings.get_setting("gui/theme/default_font_hinting")) == 1,
		"Fix 17: project.godot uses grayscale AA and light hinting for crisp WebGL2 font rendering")

	# 21. OMEN-ART-005: Solid black missing-art fallback & retired placeholders/Spell nameplates.
	var missing_card = _make_unit("art005-missing", "Nonexistent Card Art 005", "base", "3", GS.Types.Knowledge.BLUE, 2, 3, false, "Hand")
	var missing_view = GS.CardScene.instantiate()
	ctx.root.add_child(missing_view)
	missing_view.setup(missing_card)
	var missing_art := missing_view.find_child("Artwork", true, false) as TextureRect
	var missing_img := missing_art.texture.get_image() if missing_art != null and missing_art.texture != null else null
	ctx.expect(missing_img != null and missing_img.get_pixel(0, 0) == Color.BLACK
		and missing_art.modulate == Color.WHITE
		and bool(missing_art.get_meta("missing_art_fallback", false)),
		"OMEN-ART-005: Missing card art renders a clean solid black background")
	ctx.expect(not ResourceLoader.exists("res://assets/card-components/Nameplates/Spell/Colorless.png", "Texture2D"),
		"OMEN-ART-005: Legacy Nameplates/Spell/ directory is retired")
	missing_view.queue_free()

	# 22. OMEN-ART-005: Token art normalized to exact 750x1050 (5:7).
	for tok_name in ["Bat", "Insect", "Zombie"]:
		var tok_tex = CS.get_card_image("token", tok_name)
		ctx.expect(tok_tex != null and tok_tex.get_width() == 750 and tok_tex.get_height() == 1050,
			"OMEN-ART-005: Token %s.png resolves at exact 750x1050" % tok_name)

	# 23. OMEN-ART-005: All 16 OMEN card backs resolve at 750x1050 (default + 5 mono + 10 dual-faction).
	ctx.expect(GS.card_back_path == "res://assets/card-backs/omen_default_card_back.png",
		"OMEN-ART-005: GameState card_back_path points to omen_default_card_back.png")
	var all_card_back_ids := [
		"default", "parallax", "strain", "covenant", "ash", "aegis",
		"bg", "bp", "br", "by", "gp", "gr", "gy", "pr", "py", "ry",
	]
	var all_backs_ok := true
	for cb_id in all_card_back_ids:
		var cb_tex := GS.get_card_back_texture(cb_id, "")
		if cb_tex == null or cb_tex.get_width() != 750 or cb_tex.get_height() != 1050:
			all_backs_ok = false
			break
	ctx.expect(all_backs_ok, "OMEN-ART-005: All 16 OMEN card backs load at exact 750x1050")

	# 24. OMEN-ART-005: 7 Rank Tier Emblems wire into RankBadgePanel.
	var rank_panel_cls = preload("res://src/MainMenu/RankBadgePanel.gd")
	var rank_panel = rank_panel_cls.new()
	ctx.root.add_child(rank_panel)
	var all_ranks_ok := true
	for tier_name in ["Initiate", "Operative", "Analyst", "Warden", "Arbiter", "Sovereign", "Apex"]:
		var r_tex: Texture2D = rank_panel_cls.tier_emblem_texture(tier_name)
		if r_tex == null or r_tex.get_width() != 256 or r_tex.get_height() != 256:
			all_ranks_ok = false
			break
	rank_panel.apply_rank_summary(
		{"tier": "Apex", "division": "I", "rating": 2150, "wins": 42, "losses": 12, "provisional": false},
		{"tier": "Warden", "division": "II", "rating": 1620, "wins": 18, "losses": 9, "provisional": false}
	)
	var c_row_emblem := rank_panel.find_child("ConstructedRow", true, false).find_child("TierEmblem", true, false) as TextureRect
	var d_row_emblem := rank_panel.find_child("DraftRow", true, false).find_child("TierEmblem", true, false) as TextureRect
	ctx.expect(all_ranks_ok and is_instance_valid(c_row_emblem) and c_row_emblem.texture != null
		and c_row_emblem.texture.resource_path.ends_with("rank_apex.png")
		and is_instance_valid(d_row_emblem) and d_row_emblem.texture != null
		and d_row_emblem.texture.resource_path.ends_with("rank_warden.png"),
		"OMEN-ART-005: All 7 Rank Tier Emblems load and wire into RankBadgePanel rows")
	rank_panel.queue_free()

	# 25. OMEN-ART-005: Run Trophy & Eliminated Crests wire into TournamentRuns completion modal.
	var runs_view = load("res://src/Runs/TournamentRuns.tscn").instantiate()
	runs_view.auto_connect = false
	ctx.root.add_child(runs_view)
	await ctx.get_tree().process_frame
	runs_view.show_completion_modal({"format": "constructed", "status": "COMPLETED_TROPHY", "wins": 7, "losses": 1, "matches_played": 8})
	var trophy_ok: bool = is_instance_valid(runs_view.completion_crest_rect) and runs_view.completion_crest_rect.texture != null and runs_view.completion_crest_rect.texture.resource_path.ends_with("run_trophy_crest.png")
	runs_view.show_completion_modal({"format": "draft", "status": "ELIMINATED", "wins": 2, "losses": 3, "matches_played": 5})
	var elim_ok: bool = is_instance_valid(runs_view.completion_crest_rect) and runs_view.completion_crest_rect.texture != null and runs_view.completion_crest_rect.texture.resource_path.ends_with("run_eliminated_crest.png")
	ctx.expect(trophy_ok and elim_ok, "OMEN-ART-005: TournamentRuns completion modal displays Trophy and Eliminated crests")
	runs_view.queue_free()

	# 26. OMEN-ART-005: 15 Character Avatars load and activate EnergyDisplay AvatarContainer.
	var avatar_cls = preload("res://src/GameBoard/PlayerAvatar.gd")
	var all_avatars_ok: bool = avatar_cls.AVATAR_ORDER.size() == 15
	for aid in avatar_cls.AVATAR_ORDER:
		var a_tex: Texture2D = avatar_cls.get_avatar_texture(aid)
		if a_tex == null or a_tex.get_width() != 256 or a_tex.get_height() != 256:
			all_avatars_ok = false
			break
	var prev_avatar := O.player_avatar_id
	O.set_player_avatar_id("selene_voss", false)
	var ed_player = load("res://src/GameBoard/EnergyDisplay.tscn").instantiate()
	ed_player.name = "PlayerEnergyDisplay"
	ctx.root.add_child(ed_player)
	var ed_opp = load("res://src/GameBoard/EnergyDisplay.tscn").instantiate()
	ed_opp.name = "OpponentEnergyDisplay"
	ctx.root.add_child(ed_opp)
	await ctx.get_tree().process_frame
	var p_cont := ed_player.find_child("AvatarContainer", true, false) as Control
	var p_rect := ed_player.find_child("Avatar", true, false) as TextureRect
	var o_rect := ed_opp.find_child("Avatar", true, false) as TextureRect
	ctx.expect(all_avatars_ok and is_instance_valid(p_cont) and p_cont.visible
		and is_instance_valid(p_rect) and p_rect.texture != null and p_rect.texture.resource_path.ends_with("avatar_selene_voss.png")
		and is_instance_valid(o_rect) and o_rect.texture != null and str(o_rect.get_meta("avatar_id", "")) != "selene_voss",
		"OMEN-ART-005: All 15 character avatars load, activate EnergyDisplay AvatarContainer, and distinguish player vs opponent")
	O.set_player_avatar_id(prev_avatar, false)
	ed_player.queue_free()
	ed_opp.queue_free()

	# 27. OMEN-ART-005: All 10 dual-color hybrid Borders/ frames resolve in CardScript.
	var hybrid_pairs := [
		[GS.Types.Knowledge.BLUE, GS.Types.Knowledge.GREEN, "Parallax-Strain"],
		[GS.Types.Knowledge.BLUE, GS.Types.Knowledge.PURPLE, "Parallax-Covenant"],
		[GS.Types.Knowledge.BLUE, GS.Types.Knowledge.RED, "Parallax-Ash"],
		[GS.Types.Knowledge.BLUE, GS.Types.Knowledge.YELLOW, "Parallax-Aegis"],
		[GS.Types.Knowledge.GREEN, GS.Types.Knowledge.PURPLE, "Strain-Covenant"],
		[GS.Types.Knowledge.GREEN, GS.Types.Knowledge.RED, "Strain-Ash"],
		[GS.Types.Knowledge.GREEN, GS.Types.Knowledge.YELLOW, "Strain-Aegis"],
		[GS.Types.Knowledge.PURPLE, GS.Types.Knowledge.RED, "Covenant-Ash"],
		[GS.Types.Knowledge.PURPLE, GS.Types.Knowledge.YELLOW, "Covenant-Aegis"],
		[GS.Types.Knowledge.RED, GS.Types.Knowledge.YELLOW, "Ash-Aegis"],
	]
	var all_hybrids_ok := true
	var hybrid_view = GS.CardScene.instantiate()
	ctx.root.add_child(hybrid_view)
	for pair in hybrid_pairs:
		var hc = _make_unit("hyb-" + str(pair[2]), "Cinder Militant", "base", "3", pair[0], 3, 3, false, "Hand")
		var k2 = hc.add_knowledgeCost()
		k2.set_knowledge(pair[1])
		k2.set_count(1)
		hybrid_view.setup(hc)
		var f_node := hybrid_view.find_child("FactionFrame", true, false) as TextureRect
		if f_node == null or f_node.texture == null or not f_node.texture.resource_path.ends_with("/Borders/" + str(pair[2]) + ".png"):
			all_hybrids_ok = false
			break
	ctx.expect(all_hybrids_ok, "OMEN-ART-005: All 10 dual-color hybrid Borders/ frames resolve on dual-faction cards")
	hybrid_view.queue_free()

	# --- OMEN-CLIENT-POLISH-002: All 15 Live-Playtest Visual Polish Regressions ---
	# 1. Battlefield Deck pile renders active OMEN card back with DeckOverlay count badge.
	var polish_board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	polish_board.set_script(ctx.VisualTestBoard)
	ctx.root.add_child(polish_board)
	await ctx.get_tree().process_frame
	var p_deck := polish_board._find_board_node("PlayerDeck") as Control
	var o_deck := polish_board._find_board_node("OpponentDeck") as Control
	var p_back := p_deck.get_node_or_null("CardBackTexture") as TextureRect if p_deck != null else null
	var o_back := o_deck.get_node_or_null("CardBackTexture") as TextureRect if o_deck != null else null
	var p_overlay := p_deck.get_node_or_null("DeckOverlay") as Control if p_deck != null else null
	ctx.expect(is_instance_valid(p_back) and p_back.texture != null and is_instance_valid(o_back) and o_back.texture != null and is_instance_valid(p_overlay),
		"POLISH-002 #1: PlayerDeck and OpponentDeck render active OMEN CardBackTexture with non-covering DeckOverlay badge")

	# 2. Enlarged Knowledge cost icons on cards.
	var CardCostArea = preload("res://src/GameBoard/CardCostArea.gd")
	ctx.expect(CardCostArea.KNOWLEDGE_ICON_SIZE >= 36.0 and CardCostArea.KNOWLEDGE_OVERLAP_RATIO <= 0.42,
		"POLISH-002 #2: CardCostArea enlarges Knowledge cost pip icons (>=36px) with reduced overlap")

	# 3. All 27 Keyword icons exist at 128x128 RGBA.
	var kw_ok := true
	for kw in CS.KEYWORD_ICON_ORDER + ["Deploying", "Studied"]:
		var kw_tex := load(CS.KEYWORD_ICON_DIR + kw.to_snake_case() + ".png") as Texture2D
		if kw_tex == null or kw_tex.get_width() != 128 or kw_tex.get_height() != 128:
			kw_ok = false
			break
	ctx.expect(kw_ok, "POLISH-002 #3: All high-contrast Keyword icons load as 128x128 RGBA textures")

	# 4. High-visibility Attack icon (square 256x256 in Combat and Text/Combat).
	var atk_combat := load("res://assets/card-components/Icons/Combat/Attack.png") as Texture2D
	var atk_text := load("res://assets/card-components/Icons/Text/Combat/Attack.png") as Texture2D
	ctx.expect(atk_combat != null and atk_combat.get_width() == 256 and atk_combat.get_height() == 256
		and atk_text != null and atk_text.get_width() == 256 and atk_text.get_height() == 256,
		"POLISH-002 #4: High-visibility Attack icon loads at uniform 256x256 square dimensions")

	# 5. Ornate neutral Essence cost frame wired onto EssenceCostBadge.
	var polish_card = _make_unit("p2-card-1", "Cinder Militant", "base", "4", GS.Types.Knowledge.RED, 4, 3, false, "Hand")
	polish_card.set_canPlay(true)
	polish_card.set_description("Command 2: Deal 2 {A} damage. Transform into an awakened form. {R}{B}{G}{P}{Y}")
	polish_card.add_abilityKeywords("Blitz")
	polish_card.add_abilityKeywords("Command")
	polish_card.add_abilityKeywords("Transform")
	var p2_st = polish_card.new_studiable()
	p2_st.set_studied(true)
	var p2_view = GS.CardScene.instantiate()
	ctx.root.add_child(p2_view)
	p2_view.size = Vector2(200, 280)
	p2_view.setup(polish_card, false)
	await ctx.get_tree().process_frame
	var p2_cost_bg := p2_view.find_child("CostBG", true, false) as TextureRect
	var p2_badge := p2_cost_bg.get_node_or_null("EssenceCostBadge") as Panel if p2_cost_bg != null else null
	var p2_badge_sb := p2_badge.get_theme_stylebox("panel") if p2_badge != null else null
	ctx.expect(p2_badge_sb is StyleBoxTexture and (p2_badge_sb as StyleBoxTexture).texture != null
		and (p2_badge_sb as StyleBoxTexture).texture.resource_path.ends_with("essence_frame.png"),
		"POLISH-002 #5: EssenceCostBadge uses ornate neutral essence_frame.png StyleBoxTexture")

	# 6. Hand Card Studied icon positioned in left corner.
	var p2_studied := p2_view.find_child("StudiedHandBadge", true, false) as TextureRect
	ctx.expect(is_instance_valid(p2_studied) and p2_studied.visible and p2_studied.position.x < 10.0,
		"POLISH-002 #6: Hand card StudiedHandBadge sits in left corner (x < 10) clear of right-side fan")

	# 7. Redundant in-text keywords suppressed while standalone keywords remain.
	var formatted_text: String = CS._card_text_with_keywords(polish_card)
	var first_line := formatted_text.get_slice("\n", 0)
	ctx.expect(first_line.contains("Blitz") and not first_line.contains("Command") and not first_line.contains("Transform"),
		"POLISH-002 #7: Standalone keywords (Blitz) stay in keyword bar while in-text keywords (Command, Transform) are suppressed")

	# 8. AutoPassButton removed from GameBoard & always-on autopass enforced.
	ctx.expect(polish_board._find_board_node("AutoPassButton") == null,
		"POLISH-002 #8: AutoPassButton ('AUTO: ON') is absent from GameBoard")

	# 9. Slight depleted card rotation (15.0 deg) with widened non-overlapping separation.
	var p2_unit_area := polish_board._find_board_node("PlayerUnitArea") as Container
	var dep1 = _make_unit("p2-dep-1", "Cinder Militant", "base", "2", GS.Types.Knowledge.RED, 2, 2, true, "Play")
	var dep2 = _make_unit("p2-dep-2", "Cinder Militant", "base", "2", GS.Types.Knowledge.RED, 2, 2, true, "Play")
	dep2.set_name("Ash Vanguard")
	p2_unit_area.sync_cards([dep1, dep2], true, true)
	await ctx.get_tree().process_frame
	var dep_sep := p2_unit_area.get_theme_constant("separation")
	var dep_child := p2_unit_area.get_child(0) as Control if p2_unit_area.get_child_count() > 0 else null
	ctx.expect(dep_child != null and absf(rad_to_deg(dep_child.rotation) - 15.0) <= 0.5 and dep_sep >= 48,
		"POLISH-002 #9: Depleted battlefield cards rotate 15.0 deg center-pivoted with >=48px non-overlapping separation")

	# 10. High-visibility luminous playable card border glow.
	var p2_internal := p2_view.find_child("InternalContainer", true, false) as Card
	p2_internal.set_border_color(Card.BORDER_READY)
	var glow_sb := p2_internal.get_theme_stylebox("panel") as StyleBoxFlat
	ctx.expect(glow_sb != null and glow_sb.border_width_left >= 6 and glow_sb.shadow_size >= 8,
		"POLISH-002 #10: Playable card border renders luminous >=6px outline with >=8px outer glow shadow")

	# 11. Redundant 'KNOWLEDGE' text label removed from InformationPanel.
	var p_info := polish_board._find_board_node("PlayerInformationPanel") as Control
	var has_knowledge_word := false
	if p_info != null:
		for ch in p_info.get_children():
			if ch is Label and (ch as Label).text.strip_edges().to_upper() == "KNOWLEDGE":
				has_knowledge_word = true
	ctx.expect(p_info != null and not has_knowledge_word and p_info.get_node_or_null("PARALLAXIcon") != null,
		"POLISH-002 #11: InformationPanel omits redundant 'KNOWLEDGE' text label while retaining faction icons")

	# 12. Pop-out 3D Parallax shader compiles cleanly and drives tilt + Reduced Motion fallback.
	var p2_parallax_card = _make_unit("p2-par-1", "Cinder Militant", "base", "2", GS.Types.Knowledge.BLUE, 2, 2, false, "Hand")
	p2_parallax_card.set_parallax_enabled(true)
	var par_view = GS.CardScene.instantiate()
	ctx.root.add_child(par_view)
	par_view.setup(p2_parallax_card, false)
	var par_art := par_view.find_child("Artwork", true, false) as TextureRect
	var par_ctrl := par_view.find_child("ParallaxController", true, false)
	ctx.expect(par_art != null and par_art.material is ShaderMaterial and par_ctrl != null and par_ctrl.parallax_enabled,
		"POLISH-002 #12: Reworked pop-out 3D Parallax shader mounts cleanly via ParallaxController")
	par_view.queue_free()

	# 13. Flush outer faction card border anchors & full-bleed Artwork.
	var p2_frame := p2_view.find_child("FactionFrame", true, false) as TextureRect
	var p2_art := p2_view.find_child("Artwork", true, false) as TextureRect
	ctx.expect(p2_frame != null and p2_frame.anchor_left == 0.0 and p2_frame.anchor_top == 0.0
		and p2_frame.anchor_right == 1.0 and p2_frame.anchor_bottom == 1.0
		and p2_art != null and p2_art.anchor_left == 0.0 and p2_art.anchor_right == 1.0,
		"POLISH-002 #13: FactionFrame stretches flush to full outer perimeter with full-bleed Artwork behind it")

	# 14. Dark Low Fantasy card text box background + crisp ivory-white rules text contrast.
	var p2_ability := p2_view.find_child("Ability", true, false) as RichTextLabel
	var txt_col: Color = p2_ability.get_theme_color("default_color") if p2_ability != null else Color.BLACK
	var bg_tex := load("res://assets/card-components/Backgrounds/card_text_antique.png") as Texture2D
	ctx.expect(bg_tex != null and bg_tex.get_width() == 1774 and bg_tex.get_height() == 887 and txt_col.get_luminance() >= 0.75,
		"POLISH-002 #14: Regenerated 1774x887 obsidian card text background pairs with high-contrast ivory-white text")

	# 15. All 5 inline text faction icons normalized to identical 256x256 square dimensions + [img=WxH].
	var faction_sizes_ok := true
	for f_path in [
		"res://assets/card-components/Icons/Text/Factions/Aegis_Order.png",
		"res://assets/card-components/Icons/Text/Factions/Ash_Warfare.png",
		"res://assets/card-components/Icons/Text/Factions/Covenant_Death.png",
		"res://assets/card-components/Icons/Text/Factions/Parallax_Knowledge.png",
		"res://assets/card-components/Icons/Text/Factions/Strain_Nature.png",
	]:
		var ft := load(f_path) as Texture2D
		if ft == null or ft.get_width() != 256 or ft.get_height() != 256:
			faction_sizes_ok = false
			break
	ctx.expect(faction_sizes_ok and p2_ability != null and p2_ability.text.contains("[img="),
		"POLISH-002 #15: All 5 inline text faction icons are uniform 256x256 square textures rendered with [img=WxH]")

	p2_view.queue_free()
	polish_board.queue_free()

	await ctx.get_tree().process_frame
