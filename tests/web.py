"""A small web server on this computer. The emulator sees it at 10.0.2.2."""
import functools, http.server, threading


class Quiet(http.server.SimpleHTTPRequestHandler):
    def log_message(self, *a): pass


def serve(folder, port):
    s = http.server.ThreadingHTTPServer(("0.0.0.0", port), functools.partial(Quiet, directory=str(folder)))
    threading.Thread(target=s.serve_forever, daemon=True).start()
    return f"http://10.0.2.2:{port}"
