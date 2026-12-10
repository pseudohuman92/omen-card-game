extends Control

# Loading screen driven by downloader signals. On success it opens the menu;
# failures leave retry and placeholder options visible to the player.

@onready var downloader = $CardArtDownloader
@onready var status_label: Label = $Center/Panel/Margin/VBox/Status
@onready var detail_label: Label = $Center/Panel/Margin/VBox/Detail
@onready var progress_bar: ProgressBar = $Center/Panel/Margin/VBox/Progress
@onready var actions: HBoxContainer = $Center/Panel/Margin/VBox/Actions


func _ready() -> void:
	downloader.progress_changed.connect(_on_progress_changed)
	downloader.finished.connect(_on_finished)
	downloader.start()


func _on_progress_changed(completed: int, total: int, message: String) -> void:
	progress_bar.max_value = maxi(1, total)
	progress_bar.value = completed
	status_label.text = message
	detail_label.text = "%d / %d cards checked" % [completed, total] if total > 0 else "Reading card database..."


func _on_finished(total: int, existing: int, downloaded: int, failed: Array, problem: String) -> void:
	if problem.is_empty():
		status_label.text = "Card art check complete"
		detail_label.text = "%d local · %d downloaded · %d placeholders" % [existing, downloaded, failed.size()]
		progress_bar.value = progress_bar.max_value
		await get_tree().process_frame
		get_tree().change_scene_to_file("res://src/MainMenu/MainMenu.tscn")
		return
	status_label.text = "%d card images are unavailable" % failed.size() if total > 0 else "Card art check could not start"
	detail_label.text = problem if not problem.is_empty() else "Check the repository artwork connection and retry, or continue with placeholders."
	actions.show()


func _on_retry_pressed() -> void:
	actions.hide()
	downloader.start()


func _on_continue_pressed() -> void:
	get_tree().change_scene_to_file("res://src/MainMenu/MainMenu.tscn")
