import hashlib, pathlib, sys, tempfile, time


def bencode(x):
    if isinstance(x, int): return b"i%de" % x
    if isinstance(x, str): x = x.encode()
    if isinstance(x, bytes): return b"%d:%s" % (len(x), x)
    if isinstance(x, list): return b"l" + b"".join(map(bencode, x)) + b"e"
    return b"d" + b"".join(bencode(k) + bencode(v) for k, v in sorted(x.items())) + b"e"


def main(d):
    """Downloads a made-up torrent whose only source is this computer."""
    sys.path.insert(0, str(ROOT / "tests"))
    import web
    data = (ROOT / "tests/media/sample.mp4").read_bytes()
    size = 16384
    pieces = b"".join(hashlib.sha1(data[i:i + size]).digest() for i in range(0, len(data), size))
    url = web.serve(ROOT / "tests/media", 8097) + "/sample.mp4"
    torrent = bencode({"url-list": [url], "info": {"name": "sample.mp4", "length": len(data), "piece length": size, "pieces": pieces}})
    with tempfile.TemporaryDirectory() as t:
        f = pathlib.Path(t) / "example.torrent"
        f.write_bytes(torrent)
        d.push(f)
    d.grant("POST_NOTIFICATIONS", "WRITE_EXTERNAL_STORAGE", "READ_EXTERNAL_STORAGE")
    d.sh(f"appops set {d.package} MANAGE_EXTERNAL_STORAGE allow", check=False)
    d.sh(f"am start -W -a android.intent.action.VIEW -t application/x-bittorrent -d file:///sdcard/Download/example.torrent {d.package}")
    time.sleep(4)
    d.show()
    d.shot("add")
    d.tap("^Add$|fab|add_torrent", wait=20)
    d.find("^Finished$|100%|Seeding|Completed", wait=90)
    d.shot("done")


def kept(d):
    d.find("sample.mp4", wait=20)


def arabic(d):
    d.find("[\u0600-\u06ff]")
