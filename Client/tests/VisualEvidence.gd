extends RefCounted

static func capture(tree: SceneTree, checkpoint: String) -> void:
	var directory := OS.get_environment("OMEN_EVIDENCE_DIR")
	if directory.is_empty():
		return
	await tree.process_frame
	await RenderingServer.frame_post_draw
	var image := tree.root.get_texture().get_image()
	image.resize(960, 540, Image.INTERPOLATE_LANCZOS)
	if image.save_png(directory.path_join(checkpoint + ".png")) != OK:
		printerr("FAIL: Visual evidence capture")

static func frames(tree: SceneTree, checkpoint: String, first_index: int = 0) -> void:
	if OS.get_environment("OMEN_EVIDENCE_DIR").is_empty():
		return
	for index in range(first_index, 8):
		await capture(tree, "%s_%02d" % [checkpoint, index])
		await tree.create_timer(0.12).timeout
