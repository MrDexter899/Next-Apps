"""A made-up TP-Link pocket router for the emulator test. Every value is invented."""
import hashlib, json, threading
from http.server import BaseHTTPRequestHandler, HTTPServer

seen = []


class H(BaseHTTPRequestHandler):
    def log_message(self, *a): pass

    def do_GET(self): self.send_error(404)

    def do_POST(self):
        q = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        seen.append((q.get("module"), q.get("action")))
        m = q.get("module")
        if m == "authenticator" and q["action"] == 0: a = {"nonce": "abc", "result": 1}
        elif m == "authenticator": a = {"token": "T", "result": 0} if q["digest"] == hashlib.md5(b"example:abc").hexdigest() else {"result": 1}
        elif q.get("token") != "T": a = {"result": -2}
        elif m == "status": a = {"deviceInfo": {"model": "Example M0"}, "battery": {"charging": False, "voltage": "64"},
                                 "wan": {"totalStatistics": "7300000000", "dailyStatistics": "420000000"}}
        elif m == "connectedDevices": a = {"connectedDevices": [{"name": "example-phone"}, {"name": "example-laptop"}]}
        elif m == "message": a = {"result": 0, "messageList": [{"from": "Example", "receivedTime": "2030-01-01 10:00:00", "content": "Your bundle is ready"}]}
        else: a = {"result": 0}
        body = json.dumps(a).encode()
        self.send_response(200); self.send_header("Content-Length", str(len(body))); self.end_headers(); self.wfile.write(body)


def start(port=8099):
    s = HTTPServer(("0.0.0.0", port), H)
    threading.Thread(target=s.serve_forever, daemon=True).start()
