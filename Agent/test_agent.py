import unittest
import hashlib
import hmac
from agent import revision, signature_ok, db_open, enqueue, REPO
class Tests(unittest.TestCase):
    def test_signature(self):
        sig="sha256="+hmac.new(b"secret",b"body",hashlib.sha256).hexdigest()
        self.assertTrue(signature_ok(b"body",sig,"secret"))
        self.assertFalse(signature_ok(b"other",sig,"secret"))
    def test_event(self):
        e={"action":"completed","repository":{"full_name":REPO},"workflow_run":{"head_sha":"a"*64,"head_branch":"main","path":".github/workflows/server-tests.yml"}}
        self.assertEqual(revision(e),"a"*64)
        e["workflow_run"]["head_branch"]="runner-reports"
        self.assertIsNone(revision(e))
    def test_dedup(self):
        with db_open(":memory:") as db:
            enqueue(db,"a"*64); enqueue(db,"a"*64)
            self.assertEqual(db.execute("SELECT count(*) FROM jobs").fetchone()[0],1)
