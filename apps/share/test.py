import json, ssl, threading, time, urllib.request

PEER = {"alias": "Example Phone", "version": "2.1", "deviceModel": "Example", "deviceType": "mobile", "fingerprint": "example",
        "port": 53317, "protocol": "https", "download": False}


def ask(path, body, kind="application/json", timeout=90):
    context = ssl.create_default_context()  # every phone makes its own certificate, so there is no authority to check
    context.check_hostname, context.verify_mode = False, ssl.CERT_NONE
    r = urllib.request.Request("https://127.0.0.1:53317/api/localsend/v2/" + path, data=body, headers={"Content-Type": kind})
    return urllib.request.urlopen(r, context=context, timeout=timeout).read()


def main(d):
    """Sends a file the way a normal LocalSend does, using its published protocol (version 2)."""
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
