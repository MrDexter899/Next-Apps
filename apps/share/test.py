import hashlib, json, pathlib, ssl, subprocess, tempfile, threading, time, urllib.request

PEER = {"alias": "Example Phone", "version": "2.1", "deviceModel": "Example", "deviceType": "mobile", "fingerprint": "example",
        "port": 53317, "protocol": "https", "download": False}


HOME = pathlib.Path(tempfile.mkdtemp())
CARD = HOME / "cert.pem", HOME / "key.pem"  # each side shows its own certificate, made on the phone itself


def make_card():
    subprocess.run(["openssl", "req", "-x509", "-newkey", "rsa:2048", "-nodes", "-days", "365", "-subj", "/CN=Example Phone",
                    "-out", CARD[0], "-keyout", CARD[1]], check=True, capture_output=True)
    PEER["fingerprint"] = hashlib.sha256(ssl.PEM_cert_to_DER_cert(CARD[0].read_text())).hexdigest().upper()


def ask(path, body, kind="application/json", timeout=90):
    context = ssl.create_default_context()  # every phone makes its own certificate, so there is no authority to check
    context.check_hostname, context.verify_mode = False, ssl.CERT_NONE
    context.load_cert_chain(*CARD)
    r = urllib.request.Request("https://127.0.0.1:53317/api/localsend/v2/" + path, data=body, headers={"Content-Type": kind})
    return urllib.request.urlopen(r, context=context, timeout=timeout).read()


def main(d):
    """Sends a file the way a normal LocalSend does, using its published protocol (version 2)."""
    make_card()
    d.grant("POST_NOTIFICATIONS")
    d.adb("forward", "tcp:53317", "tcp:53317")
    time.sleep(5)
    data = b"hello from a made-up phone\n"
    answer = {}
    offer = json.dumps({"info": PEER, "files": {"f1": {"id": "f1", "fileName": "hello.txt", "size": len(data), "fileType": "text/plain"}}}).encode()
    t = threading.Thread(target=lambda: answer.update(json.loads(ask("prepare-upload", offer))))
    t.start()
    d.tap("^Accept$", wait=40)
    t.join(60)
    d.shot("accepted")
    ask(f"upload?sessionId={answer['sessionId']}&fileId=f1&token={answer['files']['f1']}", data, "text/plain")
    time.sleep(3)
    saved = d.sh("cat /sdcard/Download/hello.txt", check=False)
    if saved.encode() != data:
        raise AssertionError(f"the file did not arrive: {saved!r}")
    d.key("KEYCODE_BACK")


def kept(d):
    d.show()


def arabic(d):
    d.find("[\u0600-\u06ff]")
