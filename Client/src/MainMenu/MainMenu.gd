extends "res://src/GameBoard/MainContainer.gd"

# The artwork worker is an autoload, so it survives menu navigation.
@onready var art_container: Control = $ArtDownloadStatus
@onready var art_status: Label = $ArtDownloadStatus/ArtDownloadVBox/ArtDownloadRow/ArtDownloadLabel
@onready var art_progress: ProgressBar = $ArtDownloadStatus/ArtDownloadVBox/ArtDownloadProgress
@onready var art_retry: Button = $ArtDownloadStatus/ArtDownloadVBox/ArtDownloadRow/ArtDownloadRetry

func _ready() -> void:
	super._ready()
	ArtDownload.progress_changed.connect(_on_art_progress)
	ArtDownload.finished.connect(_on_art_finished)
	_refresh_art_status()
	if not ArtDownload.has_started:
		ArtDownload.start()

func _exit_tree() -> void:
	ArtDownload.progress_changed.disconnect(_on_art_progress)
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
