extends RefCounted
# Explicit named creation relationships from the approved catalogue.
const CREATED = {
  "Salvage Ordnance Shop": [
    "base.ExplosiveShot"
  ],
  "Strike Cell Safehouse": [
    "base.CinderMilitant"
  ],
  "Crimson Warmonger": [
    "base.CinderMilitant"
  ],
  "Troop Carrier": [
    "base.CinderMilitant"
  ],
  "Dropship": [
    "base.Sentry"
  ],
  "Deathless Spawn": [
    "base.DeathlessSpawn"
  ],
  "Reanimation Chamber": [
    "token.Bat"
  ],
  "Gravefront Summoner": [
    "token.Bat"
  ],
  "Ravenous Vampire": [
    "token.Bat"
  ],
  "Mortuary Reanimator": [
    "token.Zombie"
  ],
  "The Bloodworks": [
    "set2.Bloodrunner"
  ],
  "Vampireling": [
    "token.Bat"
  ],
  "Zombie Amalgam": [
    "token.Zombie"
  ],
  "Principles of Prediction": [
    "base.PredictionTerminal"
  ],
  "Applied Regeneration": [
    "base.IncubationPod"
  ],
  "Scripture of the Departed": [
    "base.BoneAltar"
  ],
  "Urban Warfare Manual": [
    "base.AmmunitionCache"
  ],
  "Civil Defense Protocol": [
    "base.ShieldStation"
  ],
  "Advanced Cognitive Theory": [
    "base.ExperimentalBreakthrough"
  ],
  "Encyclopedia of Mutations": [
    "base.MutagenicSerum"
  ],
  "The Forbidden Testament": [
    "base.InfernalContract"
  ],
  "Improvised Demolitions": [
    "base.ExplosiveShot"
  ],
  "Protective Engineering": [
    "base.ShieldTechnician"
  ],
  "Bioinformatics": [
    "set2.DirectedEvolution"
  ],
  "Occult Sciences": [
    "set2.ForbiddenAutopsy"
  ],
  "Ballistic Theory": [
    "set2.PrecisionDetonation"
  ],
  "Predictive Defense": [
    "set2.DefensiveCalculation"
  ],
  "Necrobiology": [
    "set2.RecycledBiomass"
  ],
  "Combat Evolution": [
    "set2.FrenziedMutation"
  ],
  "Biological Fortification": [
    "set2.ReinforcedTissue"
  ],
  "Rites of Ruin": [
    "set2.DesperateBargain"
  ],
  "Funeral Rites": [
    "set2.FallenGuardian"
  ],
  "Combined Arms": [
    "set2.CoveringFire"
  ],
  "Doomsday Arsenal": [
    "base.ExplosiveShot"
  ],
  "Infernal Accountant": [
    "token.Bat"
  ],
  "Chain Reaction": [
    "base.ExplosiveShot"
  ]
}
const TOKENS = {
	"token.Bat": {"id":"token.Bat","name":"Bat","types":["Unit"],"subtypes":["Bat"],"essenceCost":1,"knowledgeRequirements":{"PURPLE":1},"printedStats":{"attack":1,"health":1,"shield":0},"keywords":{"Evasive":1},"text":""},
	"token.Zombie": {"id":"token.Zombie","name":"Zombie","types":["Unit"],"subtypes":["Zombie"],"essenceCost":2,"knowledgeRequirements":{"PURPLE":1},"printedStats":{"attack":2,"health":2,"shield":0},"keywords":{"Decay":1},"text":""}
}

static func related(card, catalogue: Array) -> Array:
	var by_id := {}
	var source: Dictionary = {}
	for entry in catalogue:
		if entry is Dictionary:
			by_id[entry.get("id", "")] = entry
			if entry.get("name") == card.get_name() and str(entry.get("id", "")).get_slice(".", 0) == card.get_set():
				source = entry
	var result := []
	var target: String = str(source.get("transformInto", ""))
	if card.get_transforming() != null:
		var runtime_target: String = card.get_transforming().get_destinationFormId()
		if not runtime_target.is_empty():
			target = runtime_target
	if by_id.has(target) and target != source.get("id", ""):
		var dest_card = to_card(by_id[target])
		var VariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")
		VariantCatalog.apply_saved_preference_to_card(dest_card)
		var src_foil: int = VariantCatalog.get_card_foil_style(card)
		var dest_foil: int = VariantCatalog.get_card_foil_style(dest_card)
		var dest_art: String = VariantCatalog.get_card_art_variant_id(dest_card)
		var eff_foil: int = dest_foil if dest_foil != VariantCatalog.FOIL_STANDARD else src_foil
		var eff_textless: bool = VariantCatalog.get_card_textless(dest_card) or VariantCatalog.get_card_textless(card)
		var eff_parallax: bool = VariantCatalog.get_card_parallax_enabled(dest_card) or VariantCatalog.get_card_parallax_enabled(card)
		if eff_foil != dest_foil or eff_textless != VariantCatalog.get_card_textless(dest_card) or eff_parallax != VariantCatalog.get_card_parallax_enabled(dest_card):
			VariantCatalog.set_card_cosmetics(dest_card, dest_art, eff_foil, eff_textless, eff_parallax)
		result.append({"label":"TRANSFORMS INTO","card":dest_card})
	for id in CREATED.get(card.get_name(), []):
		var entry: Dictionary = by_id.get(id, TOKENS.get(id, {}))
		if not entry.is_empty():
			result.append({"label":"CREATES","card":to_card(entry)})
	return result

static func to_card(entry: Dictionary):
	var card = GS.Types.CardP.new()
	card.set_id(str(entry.id))
	card.set_set(str(entry.id).get_slice(".", 0))
	card.set_name(str(entry.name))
	card.set_description(str(entry.get("text", "")))
	if card.has_method("set_flavor_text"):
		card.set_flavor_text(str(entry.get("flavorText", "")))
	for type in entry.get("types", []):
		card.add_types(type)
	for subtype in entry.get("subtypes", []):
		card.add_subtypes(subtype)
	var playable = card.new_playable()
	playable.set_cost(str(int(entry.get("essenceCost", 0))))
	var colors = {"BLUE":GS.Types.Knowledge.BLUE,"GREEN":GS.Types.Knowledge.GREEN,"PURPLE":GS.Types.Knowledge.PURPLE,"RED":GS.Types.Knowledge.RED,"YELLOW":GS.Types.Knowledge.YELLOW}
	for color in entry.get("knowledgeRequirements", {}):
		if colors.has(color):
			var group = playable.add_knowledgeCost()
			group.set_knowledge(colors[color])
			group.set_count(int(entry.knowledgeRequirements[color]))
	var stats = entry.get("printedStats")
	if stats is Dictionary:
		var combat = card.new_damagable().new_combat()
		combat.set_attack(int(stats.get("attack", 0)))
		combat.set_health(int(stats.get("health", 0)))
		combat.set_shield(int(stats.get("shield", 0)))
	for keyword in entry.get("keywords", {}):
		var value = int(entry.keywords[keyword])
		if value > 0:
			if keyword in ["Regenerate", "Adapt", "Debt", "Forecast", "Insight", "Mobilize"]:
				var numbered = card.add_numberedKeywords()
				numbered.set_name(keyword)
				numbered.set_value(value)
			else:
				card.add_abilityKeywords(keyword)
	return card
