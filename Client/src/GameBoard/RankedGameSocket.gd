extends "res://src/GameSocket.gd"

const RankBadgePanel = preload("res://src/MainMenu/RankBadgePanel.gd")

func decode_proto_message(data):
	var probe = GS.ServerGameMessages.ServerGameMessage.new()
	if probe.from_bytes(data) == GS.ServerGameMessages.PB_ERR.NO_ERRORS and probe.has_gameEnd():
		RankBadgePanel.store_from_game_end(probe.get_gameEnd())
	return super.decode_proto_message(data)
