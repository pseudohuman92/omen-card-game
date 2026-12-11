extends "res://src/ServerSocket.gd"

const RankBadgePanel = preload("res://src/MainMenu/RankBadgePanel.gd")

func decode_proto_message(data):
	var probe = GS.ServerMessages.ServerMessage.new()
	if probe.from_bytes(data) == GS.ServerMessages.PB_ERR.NO_ERRORS and probe.has_loginResponse():
		RankBadgePanel.store_from_login_response(probe.get_loginResponse())
	return super.decode_proto_message(data)
