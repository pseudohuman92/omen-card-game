# OMEN protocol schemas

This directory is the single authoritative, directly tracked protobuf schema source for the Java server and Godot client. It is no longer a Git submodule. Maven generates Java bindings from these files. Regenerate Godot bindings with `python3 Scripts/protocol_schema.py --generate` from the repository root. Preserve existing protobuf field tags and enum values.
