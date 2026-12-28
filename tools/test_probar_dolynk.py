import hashlib
import hmac
import io
import json
import unittest

from probar_dolynk import (
    DoLynk, DiagnosticError, TOKEN_PATH, DEVICES_PATH, signature
)


class FakeTransport:
    def __init__(self, responses):
        self.responses = iter(responses)
        self.requests = []

    def open(self, request, timeout):
        self.requests.append(request)
        return io.BytesIO(json.dumps(next(self.responses)).encode())


class Tests(unittest.TestCase):
    def test_signature_login(self):
        expected = hmac.new(b"sk", b"ak123noncePOST", hashlib.sha512).hexdigest().upper()
        self.assertEqual(signature("ak", "sk", "123", "nonce"), expected)

    def test_signature_business(self):
        digest = hashlib.sha512(b'{"a":1}').hexdigest()
        expected = hmac.new(b"sk", ("aktok123noncePOST\n" + digest).encode(),
                            hashlib.sha512).hexdigest().upper()
        self.assertEqual(signature("ak", "sk", "123", "nonce", "tok", '{ "a": 1 }'), expected)

    def test_read_only_flow(self):
        transport = FakeTransport([
            {"success": True, "data": {"appAccessToken": "testtoken"}},
            {"success": True, "data": {"totalRows": 2,
             "pageData": [{"deviceList": [{}, {}]}]}},
        ])
        client = DoLynk("open-api-or.dolynkcloud.com", "product", "ak", "sk",
                        "account", opener=transport)
        self.assertEqual(client.count_devices(), (2, 2))
        requests = transport.requests
        self.assertTrue(requests[0].full_url.endswith(TOKEN_PATH))
        self.assertTrue(requests[1].full_url.endswith(DEVICES_PATH))
        self.assertEqual(requests[0].data, b"")
        self.assertEqual(json.loads(requests[1].data), {"pageNum": 1, "pageSize": "20"})
        self.assertEqual(requests[1].get_header("Appaccesstoken"), "testtoken")
        self.assertNotIn("sk", str(requests[1].headers.values()))

    def test_reject_other_host(self):
        with self.assertRaises(DiagnosticError):
            DoLynk("example.com", "p", "ak", "sk", "account")

    def test_reject_mutation(self):
        transport = FakeTransport([])
        client = DoLynk("open-api-or.dolynkcloud.com", "p", "ak", "sk",
                        "account", opener=transport)
        with self.assertRaises(DiagnosticError):
            client.post("/open-api/api-iot/device/deleteDevice")
        self.assertEqual(transport.requests, [])

    def test_auth_denied_stops(self):
        transport = FakeTransport([{"success": False, "code": "DENIED"}])
        client = DoLynk("open-api-or.dolynkcloud.com", "p", "ak", "sk",
                        "account", opener=transport)
        with self.assertRaises(DiagnosticError):
            client.count_devices()
        self.assertEqual(len(transport.requests), 1)


if __name__ == "__main__":
    unittest.main()
