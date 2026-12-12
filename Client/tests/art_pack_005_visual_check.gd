extends Control
## Graphical verification scene for OMEN-ART-005 (run under xvfb-run -a).
## Captures two frames via VisualEvidence (OMEN_EVIDENCE_DIR):
##   1. art_pack_showcase.png — 7 Rank Emblems (RankBadgePanel), 15 Avatars (EnergyDisplay),
##      dual-color hybrid card borders, OMEN card backs, and missing-art black fallback card.
##   2. runs_crest_modal.png — TournamentRuns Trophy completion modal with Run Trophy Crest.

const VisualEvidence = preload("res://tests/VisualEvidence.gd")
const RankBadgePanel = preload("res://src/MainMenu/RankBadgePanel.gd")
const PlayerAvatar = preload("res://src/GameBoard/PlayerAvatar.gd")

func _ready() -> void:
	await _capture_showcase()
	await _capture_runs_modal()
	print("ART_PACK_005_VISUAL_CHECK_OK")
	get_tree().quit(0)

func _wait_frames(n: int) -> void:
	for _i in range(n):
		await get_tree().process_frame

func _make_card_proto(id: String, card_name: String, set_name: String, colors: Array, atk: int, hp: int):
	var c = GS.Types.CardP.new()
	c.set_id(id)
	c.set_name(card_name)
	c.set_set(set_name)
	c.add_types("Unit")
	var playable = c.new_playable()
	playable.set_cost("3")
	for col in colors:
		var kc = playable.add_knowledgeCost()
		kc.set_knowledge(col)
		kc.set_count(1)
	var combat = c.new_damagable().new_combat()
	combat.set_attack(atk)
	combat.set_health(hp)
	combat.set_shield(0)
	c.set_description("Hybrid art pack visual check.")
	c.set_Zone("Hand")
	return c

func _capture_showcase() -> void:
	var bg := ColorRect.new()
	bg.color = Color("#111519")
	bg.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(bg)

	var root_vbox := VBoxContainer.new()
	root_vbox.position = Vector2(36, 28)
	root_vbox.size = Vector2(1848, 1024)
	root_vbox.add_theme_constant_override("separation", 20)
	add_child(root_vbox)

	# Row 1: RankBadgePanel + 7 Rank Emblems + EnergyDisplay Avatars
	var top_row := HBoxContainer.new()
	top_row.add_theme_constant_override("separation", 28)
	root_vbox.add_child(top_row)

	var rp = RankBadgePanel.new()
	rp.apply_rank_summary(
		{"tier": "Apex", "division": "I", "rating": 2180, "wins": 45, "losses": 11, "provisional": false},
		{"tier": "Sovereign", "division": "II", "rating": 1910, "wins": 28, "losses": 10, "provisional": false}
	)
	top_row.add_child(rp)

	var rank_strip := HBoxContainer.new()
	rank_strip.add_theme_constant_override("separation", 10)
	for tier_name in ["Initiate", "Operative", "Analyst", "Warden", "Arbiter", "Sovereign", "Apex"]:
		var tr := TextureRect.new()
		tr.texture = RankBadgePanel.tier_emblem_texture(tier_name)
		tr.custom_minimum_size = Vector2(72, 72)
		tr.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		tr.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		rank_strip.add_child(tr)
	top_row.add_child(rank_strip)

	O.set_player_avatar_id("selene_voss", false)
	var ed_p: Control = load("res://src/GameBoard/EnergyDisplay.tscn").instantiate()
	ed_p.name = "PlayerEnergyDisplay"
	ed_p.custom_minimum_size = Vector2(140, 140)
	top_row.add_child(ed_p)

	var ed_o: Control = load("res://src/GameBoard/EnergyDisplay.tscn").instantiate()
	ed_o.name = "OpponentEnergyDisplay"
	ed_o.custom_minimum_size = Vector2(140, 140)
	top_row.add_child(ed_o)

	# Row 2: Hybrid Border Cards + Token + Missing Art Black Background Fallback Card
	var cards_row := HBoxContainer.new()
	cards_row.add_theme_constant_override("separation", 20)
	root_vbox.add_child(cards_row)

	var sample_cards := [
		_make_card_proto("h1", "Cinder Militant", "base", [GS.Types.Knowledge.BLUE, GS.Types.Knowledge.RED], 3, 2),
		_make_card_proto("h2", "Apex Predator", "base", [GS.Types.Knowledge.GREEN, GS.Types.Knowledge.PURPLE], 5, 5),
		_make_card_proto("h3", "Death Warrant", "base", [GS.Types.Knowledge.PURPLE, GS.Types.Knowledge.YELLOW], 4, 4),
		_make_card_proto("h4", "Bat", "token", [GS.Types.Knowledge.PURPLE], 1, 1),
		_make_card_proto("h5", "Missing Art Fallback Demo", "base", [GS.Types.Knowledge.RED, GS.Types.Knowledge.YELLOW], 2, 2),
	]
	for sc in sample_cards:
		var holder := Control.new()
		holder.custom_minimum_size = Vector2(230, 322)
		var cv: Control = GS.CardScene.instantiate()
		cv.custom_minimum_size = Vector2(230, 322)
		cv.size = Vector2(230, 322)
		holder.add_child(cv)
		cv.setup(sc)
		cards_row.add_child(holder)

	# Row 3: OMEN Card Backs sample (Default + 5 Mono + 3 Hybrids)
	var backs_row := HBoxContainer.new()
	backs_row.add_theme_constant_override("separation", 16)
	root_vbox.add_child(backs_row)
	for cb_id in ["default", "parallax", "strain", "covenant", "ash", "aegis", "br", "gp", "ry"]:
		var tr := TextureRect.new()
		tr.texture = GS.get_card_back_texture(cb_id, "")
		tr.custom_minimum_size = Vector2(165, 231)
		tr.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		tr.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		backs_row.add_child(tr)

	# Row 4: 15 Character Avatars strip
	var av_row := HBoxContainer.new()
	av_row.add_theme_constant_override("separation", 10)
	root_vbox.add_child(av_row)
	for aid in PlayerAvatar.AVATAR_ORDER:
		var tr := TextureRect.new()
		tr.texture = PlayerAvatar.get_avatar_texture(aid)
		tr.custom_minimum_size = Vector2(96, 96)
		tr.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		tr.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		av_row.add_child(tr)

	await _wait_frames(4)
	await VisualEvidence.capture(get_tree(), "art_pack_showcase")
	bg.queue_free()
	root_vbox.queue_free()

func _capture_runs_modal() -> void:
	var runs = load("res://src/Runs/TournamentRuns.tscn").instantiate()
	runs.auto_connect = false
	add_child(runs)
	await _wait_frames(3)
	runs.show_completion_modal({"format": "constructed", "status": "COMPLETED_TROPHY", "wins": 7, "losses": 1, "matches_played": 8})
	await _wait_frames(4)
	await VisualEvidence.capture(get_tree(), "runs_crest_modal")
	runs.queue_free()
