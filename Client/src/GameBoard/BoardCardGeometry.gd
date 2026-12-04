extends RefCounted
## Shared card geometry in canvas coordinates, including hover and moving copies.

static func screen_card_rect(view):
	var transform = view.get_global_transform_with_canvas()
	var offset = Vector2.ZERO
	var internal = view.find_child("InternalContainer", true, false)
	if internal != null and internal.has_method("get_hover_offset"):
		offset = internal.get_hover_offset()
	return Rect2(transform * offset, view.size * transform.get_scale().abs())

static func card_center(board: CanvasItem, movement, id, view):
	if is_instance_valid(movement) and movement.motions.has(id):
		var rect = movement.current_rect(id, view)
		return board.get_global_transform_with_canvas().affine_inverse() * rect.get_center()
	var offset = Vector2.ZERO
	var internal = view.find_child("InternalContainer", true, false)
	if internal != null and internal.has_method("get_hover_offset"):
		offset = internal.get_hover_offset()
	var center = view.get_global_transform_with_canvas() * (view.size * 0.5 + offset)
	return board.get_global_transform_with_canvas().affine_inverse() * center
