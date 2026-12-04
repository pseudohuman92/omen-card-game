import unittest
from run_backend_integration import sanitize_server_log, sanitize_client_log, validate_client_log

class SanitizerTests(unittest.TestCase):
    def test_server(self):
        raw = "java.io.IOException: password=synthetic-secret\n at com.visitor.server.AiEndpoint.send(AiEndpoint.java:42)\nhttps://example.invalid/private\nOMEN_AI_TERMINAL_SEND_COMPLETE"
        self.assertEqual(sanitize_server_log(raw), ["java.io.IOException", "at com.visitor.server.AiEndpoint.send(AiEndpoint.java:42)", "OMEN_AI_TERMINAL_SEND_COMPLETE"])

    def test_client(self):
        raw = "ERROR: token=synthetic-secret\nres://src/GameSocket.gd:42\n/home/private/config\nRegression checks: 3; failures: 0"
        self.assertEqual(sanitize_client_log(raw), ["ERROR: [message omitted]", "res://src/GameSocket.gd:42", "Regression checks: 3; failures: 0"])
        self.assertEqual(validate_client_log(["https://example.invalid", "src/../secret.gd:1"]), [])
        self.assertEqual(len(sanitize_client_log("ERROR: secret\n" * 100)), 40)

if __name__ == "__main__":
    unittest.main()
