import unittest
from run_backend_integration import sanitize_server_log, sanitize_client_log, validate_client_log, exception_evidence, unexpected_server_failure, finalize_server_diagnostics, client_runtime_failure

class SanitizerTests(unittest.TestCase):
    def test_preserve_messages(self):
        raw = "java.io.IOException: connection reset\nUnexpected debug output\n at com.visitor.server.AiEndpoint.send(AiEndpoint.java:42)"
        self.assertEqual(sanitize_server_log(raw), raw.splitlines())

    def test_file_uri(self):
        raw = "Jetty{file:///home/synthetic-user/private,jar:file:/tmp/private.jar!/}"
        safe = "\n".join(sanitize_server_log(raw))
        self.assertNotIn("/home/", safe)
        self.assertNotIn("/tmp/", safe)
        self.assertIn("[REDACTED FILE URI]", safe)

    def test_redaction(self):
        raw = "ERROR: password=synthetic-secret\nAuthorization: Bearer fake-token\nhttps://example.invalid/private\n/home/private/config\n127.0.0.1\nres://src/GameSocket.gd:42\nRegression checks: 3; failures: 0"
        safe = "\n".join(sanitize_client_log(raw))
        for secret in ("synthetic-secret", "fake-token", "example.invalid", "/home/private", "127.0.0.1"):
            self.assertNotIn(secret, safe)
        self.assertIn("res://src/GameSocket.gd:42", safe)
        self.assertIn("Regression checks: 3; failures: 0", safe)
        self.assertEqual(validate_client_log(safe.splitlines()), safe.splitlines())
        self.assertEqual(len(sanitize_client_log("debug\n" * 100)), 80)
        self.assertEqual(sanitize_client_log("OMEN_INTEGRATION_CHECKS=19;FAILURES=2\nOMEN_SECRET=private"), ["OMEN_INTEGRATION_CHECKS=19;FAILURES=2", "[REDACTED ENV]"])

    def test_exception_evidence_survives_tail(self):
        raw = "Match task failed\njava.lang.NullPointerException: password=synthetic-secret\n at com.visitor.game.MatchExecutor.wrap(MatchExecutor.java:42)\n" + "ordinary output\n" * 1500
        evidence = "\n".join(exception_evidence(raw))
        self.assertIn("NullPointerException", evidence)
        self.assertIn("MatchExecutor.java:42", evidence)
        self.assertNotIn("synthetic-secret", evidence)
        self.assertNotIn("NullPointerException", "\n".join(sanitize_server_log(raw)))
        self.assertLessEqual(len(exception_evidence(raw)), 400)

    def test_unexpected_server_failure(self):
        self.assertTrue(unexpected_server_failure(["server_match_task_failed"]))
        self.assertTrue(unexpected_server_failure(["server_null_pointer"]))
        self.assertFalse(unexpected_server_failure([]))
        self.assertFalse(unexpected_server_failure(["server_cancelled"]))

    def test_shutdown_exception_invalidates_success(self):
        report = {"status": "passed", "error_category": "none",
                  "integration": {"status": "passed", "checks": 94, "failures": 0, "diagnostics": []}}
        finalize_server_diagnostics(report, "Match task failed\njava.lang.NullPointerException")
        self.assertEqual(report["status"], "failed")
        self.assertEqual(report["integration"]["status"], "failed")
        self.assertEqual(report["error_category"], "server_exception")
        self.assertEqual(report["integration"]["checks"], 94)
        self.assertIn("server_null_pointer", report["integration"]["diagnostics"])

    def test_client_runtime_failure(self):
        self.assertTrue(client_runtime_failure('ERROR: Lambda capture at index 0 was freed.\n' + 'debug\n' * 100))
        self.assertTrue(client_runtime_failure('SCRIPT ERROR: Invalid call'))
        self.assertFalse(client_runtime_failure('ordinary output\nOMEN_INTEGRATION_CHECKS=106;FAILURES=0'))

if __name__ == "__main__":
    unittest.main()
