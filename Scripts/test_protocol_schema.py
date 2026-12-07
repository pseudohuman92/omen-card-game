"""Regression checks for the single-source protocol schema layout."""
import importlib.util
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).resolve().parents[1] / "Scripts" / "protocol_schema.py"
spec = importlib.util.spec_from_file_location("protocol_schema", SCRIPT)
protocol_schema = importlib.util.module_from_spec(spec)
spec.loader.exec_module(protocol_schema)


class ProtocolSchemaTest(unittest.TestCase):
    def test_repository_has_no_client_schema_copies(self):
        self.assertTrue(protocol_schema.validate())

    def test_godot_cli_reads_user_arguments_and_propagates_failures(self):
        cli = (protocol_schema.CLIENT / "addons" / "protobuf" / "protobuf_cmdln.gd").read_text()
        self.assertIn("OS.get_cmdline_user_args()", cli)
        self.assertNotIn("OS.get_cmdline_args()", cli)
        self.assertIn("quit(1)", cli)

    def test_generated_whitespace_normalization_is_deterministic(self):
        original = protocol_schema.OUTPUT
        with tempfile.TemporaryDirectory() as directory:
            protocol_schema.OUTPUT = Path(directory)
            try:
                for name in protocol_schema.NAMES:
                    (protocol_schema.OUTPUT / (name + ".gd")).write_bytes(
                        b"class Example:  \\n\\tpass\\t\\nvalue = 1\\r\\n")
                protocol_schema.normalize_generated_whitespace()
                expected = b"class Example:\\n\\tpass\\nvalue = 1\\r\\n"
                for name in protocol_schema.NAMES:
                    path = protocol_schema.OUTPUT / (name + ".gd")
                    self.assertEqual(path.read_bytes(), expected)
                protocol_schema.normalize_generated_whitespace()
                for name in protocol_schema.NAMES:
                    self.assertEqual((protocol_schema.OUTPUT / (name + ".gd")).read_bytes(), expected)
            finally:
                protocol_schema.OUTPUT = original

    def test_duplicate_and_missing_schemas_are_rejected(self):
        original_source, original_output = protocol_schema.SOURCE, protocol_schema.OUTPUT
        with tempfile.TemporaryDirectory() as directory:
            source = Path(directory) / "source"
            output = Path(directory) / "client"
            source.mkdir()
            output.mkdir()
            try:
                protocol_schema.SOURCE, protocol_schema.OUTPUT = source, output
                self.assertFalse(protocol_schema.validate())
                for name in protocol_schema.NAMES:
                    (source / (name + ".proto")).write_text('syntax = "proto3";\n')
                self.assertTrue(protocol_schema.validate())
                (output / "Types.proto").write_text('syntax = "proto3";\n')
                self.assertFalse(protocol_schema.validate())
            finally:
                protocol_schema.SOURCE, protocol_schema.OUTPUT = original_source, original_output


if __name__ == "__main__":
    unittest.main()
