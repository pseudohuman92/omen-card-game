# Protocol generation

The only maintained protobuf schema source is `Server/src/main/proto/`, tracked
in this repository. The Java server's Maven build generates Java bindings from
that directory. The Godot client keeps generated `*.gd` bindings in this
directory, **not** another set of `*.proto` sources.

From the repository root:

```sh
python3 Scripts/protocol_schema.py --check
python3 Scripts/protocol_schema.py --generate
```

The second command requires Godot on PATH and invokes the existing
`addons/protobuf/protobuf_cmdln.gd` generator for each of the five schemas,
then `Client/tools/sync_card_property_accessors.py` for CardP convenience
getters. Run it whenever authoritative schema files change, review generated
GDScript, and commit generated bindings when necessary. Do not hand-edit
generated bindings or recreate client-local schema copies.

For clean checkouts, ensure the authoritative `Server/src/main/proto` directory is present in the checkout before generating. The source is required for regeneration,
not for running an exported Godot client with its committed bindings.
