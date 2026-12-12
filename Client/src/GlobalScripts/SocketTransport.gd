extends RefCounted
## Shared transport primitives. Endpoint adapters own polling and close policy.

## Periodic WebSocket Ping interval in seconds (safely below nginx/ALB 60s idle timeouts).
const DEFAULT_HEARTBEAT_INTERVAL_SEC := 20.0

static func configure_keepalive(peer: WebSocketPeer, interval_sec: float = DEFAULT_HEARTBEAT_INTERVAL_SEC) -> void:
	if peer == null:
		return
	peer.heartbeat_interval = maxf(0.0, interval_sec)

static func ensure_keepalive(peer: WebSocketPeer, interval_sec: float = DEFAULT_HEARTBEAT_INTERVAL_SEC) -> void:
	if peer == null:
		return
	if peer.heartbeat_interval <= 0.0 and interval_sec > 0.0:
		peer.heartbeat_interval = interval_sec

static func poll_state(peer: WebSocketPeer) -> int:
	var pre_state := peer.get_ready_state()
	if pre_state == WebSocketPeer.STATE_CONNECTING or pre_state == WebSocketPeer.STATE_OPEN:
		ensure_keepalive(peer)
	peer.poll()
	return peer.get_ready_state()

static func drain(peer: WebSocketPeer, receive: Callable) -> void:
	while peer.get_available_packet_count() > 0:
		receive.call(peer.get_packet())

static func closed_reason(peer: WebSocketPeer, endpoint: String) -> String:
	return "%s connection closed (%d): %s" % [endpoint, peer.get_close_code(), peer.get_close_reason()]

static func send_bytes(peer: WebSocketPeer, payload: PackedByteArray, mode: int = WebSocketPeer.WRITE_MODE_BINARY) -> Error:
	if peer.get_ready_state() != WebSocketPeer.STATE_OPEN:
		return ERR_UNAVAILABLE
	return peer.send(payload, mode)

static func begin_close(peer: WebSocketPeer, reason: String) -> bool:
	peer.heartbeat_interval = 0.0
	var state := peer.get_ready_state()

	if state == WebSocketPeer.STATE_OPEN or state == WebSocketPeer.STATE_CONNECTING:
		var close_code := 1000 if OS.has_feature("web") else 1001
		peer.close(close_code, reason)

	return peer.get_ready_state() != WebSocketPeer.STATE_CLOSED

static func discard_packets(peer: WebSocketPeer) -> void:
	while peer.get_available_packet_count() > 0:
		peer.get_packet()
