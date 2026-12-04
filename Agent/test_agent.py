import hashlib
import hmac
import json
import unittest
from agent import authenticated, event_revision, database, enqueue, collect, REPO

class AgentTests(unittest.TestCase):
    def test_signature(self):
        body = b"{}"
        signature = "sha256=" + hmac.new(b"secret", body, hashlib.sha256).hexdigest()
        self.assertTrue(authenticated(body, signature, "secret"))
        self.assertFalse(authenticated(b"changed", signature, "secret"))
        self.assertFalse(authenticated(body, signature, ""))
    def test_event_scope(self):
        event = {"action":"completed","repository":{"full_name":REPO},"workflow_run":{"head_sha":"a"*64,"head_branch":"main","path":".github/workflows/server-tests.yml"}}
        self.assertEqual(event_revision(event), "a"*64)
        event["workflow_run"]["head_branch"] = "runner-reports"
        self.assertIsNone(event_revision(event))
    def test_deduplication(self):
        db = database(":memory:")
        enqueue(db, "a"*64)
        enqueue(db, "a"*64)
        self.assertEqual(db.execute("SELECT count(*) FROM jobs").fetchone()[0], 1)
    def test_revision_gate(self):
        reader = lambda p,r: json.dumps({"revision":"b"*64,"status":"passed"})
        self.assertIsNone(collect("a"*64, ["integration"], reader))
        self.assertIsNotNone(collect("b"*64, ["integration"], reader))

if __name__ == "__main__":
    unittest.main()
