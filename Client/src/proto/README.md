# Protocol generation

The shared schema source is `visitor-rules-engine/src/main/proto`. Mirror its
`.proto` changes here. After editing a schema, regenerate every affected `.gd`
file with `addons/protobuf/protobuf_cmdln.gd`, then run
`python3 tools/sync_card_property_accessors.py`. The helper exposes convenient
CardP getters while the wire format stores values only in typed property
messages.
