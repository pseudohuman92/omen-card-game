import json
import tempfile
import unittest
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
            icons.mkdir(parents=True)
            im=Image.new("RGBA",(12,10))
            im.paste((100,120,140,255),(2,2,10,8))
            im.save(icons/"first_strike.png")
            im.save(icons/"copy.png")
            (icons/"bad.png").write_bytes(b"invalid")
            (icons/"vector.svg").write_text('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 10 10"/>')
            (root/"Client/test.gd").write_text('const ICON = "res://assets/card-components/Icons/first_strike.png"')
            r=audit_client(root)
            self.assertEqual(r["total"],4)
            self.assertEqual(r["missing_keyword_icons"],["Debt"])
            self.assertEqual(r["missing_type_icons"],["Action"])
            self.assertEqual(len(r["exact_pixel_duplicates"]),1)
            self.assertEqual(len(r["exact_file_duplicates"]),1)
            row=next(x for x in r["images"] if x["path"].endswith("first_strike.png"))
            self.assertTrue(row["literal_reference"])
            self.assertEqual(row["alpha_bounds"],[2,2,10,8])
            self.assertIn("non_square_icon",row["issues"])
            self.assertIn("transparent_padding",row["issues"])
            self.assertIn("decode_failed",next(x for x in r["images"] if x["path"].endswith("bad.png"))["issues"])
