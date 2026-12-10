import json
import tempfile
import unittest
import warnings
from pathlib import Path
from PIL import Image
from client_asset_audit import audit_client

class ClientAuditTest(unittest.TestCase):
    def test_inventory(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d)
            (root/"Guides").mkdir()
            (root/"Guides/omen_cards.json").write_text(json.dumps({"cards":[{"types":["Action"],"keywords":{"FirstStrike":1,"Debt":1}}]}))
            icons=root/"Client/assets/card-components/Icons"
            kw_icons=icons/"Keywords"
            kw_icons.mkdir(parents=True)
            im=Image.new("RGBA",(12,10))
            im.paste((100,120,140,255),(2,2,10,8))
            im.save(kw_icons/"first_strike.png")
            # Root-level Icons/debt.png must not satisfy Icons/Keywords/debt.png
            im.save(icons/"debt.png")
            (icons/"bad.png").write_bytes(b"invalid")
            (icons/"vector.svg").write_text('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 10 10"/>')
            (root/"Client/test.gd").write_text('const ICON = "res://assets/card-components/Icons/Keywords/first_strike.png"')
            r=audit_client(root)
            self.assertEqual(r["total"],4)
            self.assertEqual(r["missing_keyword_icons"],["Debt"])
            self.assertEqual(r["missing_type_icons"],["Action"])
            self.assertEqual(len(r["exact_pixel_duplicates"]),1)
            self.assertEqual(len(r["exact_file_duplicates"]),1)
            row=next(x for x in r["images"] if x["path"].endswith("Keywords/first_strike.png"))
            self.assertTrue(row["literal_reference"])
            self.assertEqual(row["alpha_bounds"],[2,2,10,8])
            self.assertIn("non_square_icon",row["issues"])
            self.assertIn("transparent_padding",row["issues"])
            self.assertIn("decode_failed",next(x for x in r["images"] if x["path"].endswith("bad.png"))["issues"])

    def test_no_pillow_deprecation_and_edge_cases(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d)
            (root/"Guides").mkdir()
            (root/"Guides/omen_cards.json").write_text(json.dumps({"cards":[{"types":["Unit"],"keywords":{}}]}))
            with self.assertRaises(ValueError):
                audit_client(root)
            icons=root/"Client/assets/card-components/Icons"
            icons.mkdir(parents=True)
            big=Image.new("RGBA",(600,600),(10,20,30,255))
            big.save(icons/"big.png")
            (icons/"broken.svg").write_text("<not-svg/>")
            with warnings.catch_warnings(record=True) as caught:
                warnings.simplefilter("always", DeprecationWarning)
                r=audit_client(root)
            dep_warnings=[w for w in caught if issubclass(w.category, DeprecationWarning)]
            self.assertEqual(dep_warnings, [])
            big_row=next(x for x in r["images"] if x["path"].endswith("big.png"))
            self.assertIn("large_icon_review", big_row["issues"])
            svg_row=next(x for x in r["images"] if x["path"].endswith("broken.svg"))
            self.assertIn("decode_failed", svg_row["issues"])
            self.assertEqual(r["missing_nameplate_types"], ["Unit"])
            self.assertEqual(r["missing_combat_text_icons"], ["Attack", "Health", "Shield", "Use"])
