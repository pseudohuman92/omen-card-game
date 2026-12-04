extends VBoxContainer

# Called only when the displayed player's energy/max-energy/health changes.
func update_player(player):
	var energy = "%d/%d" % [player.get_energy(), player.get_maxEnergy()] if player else "0/0"
	var health = str(player.get_health()) if player else "0"
	var energy_label = find_child("EnergyLabel")
	var health_label = find_child("HealthLabel")
	if energy_label.text != energy:
		energy_label.text = energy
	if health_label.text != health:
		health_label.text = health
