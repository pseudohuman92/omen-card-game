extends "res://src/GameBoard/MainContainer.gd"

const TouchInput = preload("res://src/Cards/TouchInput.gd")

# The artwork worker is an autoload, so it survives menu navigation.
@onready var art_container: MarginContainer = $ArtDownloadStatus
@onready var art_status: Label = $ArtDownloadStatus/ArtDownloadVBox/ArtDownloadRow/ArtDownloadLabel
@onready var art_progress: ProgressBar = $ArtDownloadStatus/ArtDownloadVBox/ArtDownloadProgress
@onready var art_retry: Button = $ArtDownloadStatus/ArtDownloadVBox/ArtDownloadRow/ArtDownloadRetry
@onready var omen_logo: TextureRect = $OmenLogo

func _ready() -> void:
	super._ready()
	if is_instance_valid(art_retry):
		art_retry.custom_minimum_size = Vector2(maxf(art_retry.custom_minimum_size.x, 120.0), maxf(art_retry.custom_minimum_size.y, 46.0))
	_apply_safe_area()
	get_viewport().size_changed.connect(_apply_safe_area)
	ArtDownload.progress_changed.connect(_on_art_progress)
	ArtDownload.finished.connect(_on_art_finished)
	_refresh_art_status()
	if not ArtDownload.has_started:
		ArtDownload.start()

func _apply_safe_area() -> void:
	var safe := TouchInput.get_safe_insets(get_viewport())
	if is_instance_valid(omen_logo):
		omen_logo.offset_top = 56.0 + float(safe["top"])
		omen_logo.offset_bottom = 222.0 + float(safe["top"])
	if is_instance_valid(art_container):
		art_container.add_theme_constant_override("margin_left", int(roundf(32.0 + float(safe["left"]))))
		art_container.add_theme_constant_override("margin_right", int(roundf(32.0 + float(safe["right"]))))
		art_container.add_theme_constant_override("margin_bottom", int(roundf(16.0 + float(safe["bottom"]))))

func _exit_tree() -> void:
	if ArtDownload.progress_changed.is_connected(_on_art_progress):
		ArtDownload.progress_changed.disconnect(_on_art_progress)
	if ArtDownload.finished.is_connected(_on_art_finished):
		ArtDownload.finished.disconnect(_on_art_finished)

func _refresh_art_status() -> void:
	art_container.visible = not _art_is_complete(ArtDownload.last_total, ArtDownload.last_completed, ArtDownload.last_failed_count, ArtDownload.last_problem)
	art_progress.max_value = maxi(1, ArtDownload.last_total)
	art_progress.value = ArtDownload.last_completed
	art_status.text = ArtDownload.last_message
	art_retry.visible = ArtDownload.last_problem != "" and not ArtDownload.is_running()

func _on_art_progress(completed: int, total: int, message: String) -> void:
	art_container.show()
	art_progress.max_value = maxi(1, total)
	art_progress.value = completed
	art_status.text = message
	art_retry.hide()

func _on_art_finished(total: int, existing: int, downloaded: int, failed: Array, problem: String) -> void:
	art_container.visible = not _art_is_complete(total, total, failed.size(), problem)
	art_progress.max_value = maxi(1, total)
	art_progress.value = total
	if problem.is_empty():
		art_status.text = "Card art ready: %d local, %d downloaded, %d placeholders" % [existing, downloaded, failed.size()]
	else:
		art_status.text = "Card art unavailable: %s (placeholders enabled)" % problem
	art_retry.visible = not problem.is_empty()

func _on_art_retry_pressed() -> void:
	art_retry.hide()
	ArtDownload.start()

func _art_is_complete(total: int, completed: int, failed_count: int, problem: String) -> bool:
	return total > 0 and completed >= total and failed_count == 0 and problem.is_empty()
