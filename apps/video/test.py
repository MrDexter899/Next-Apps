def main(d):
    d.grant("READ_MEDIA_VIDEO", "READ_EXTERNAL_STORAGE")
    d.push(ROOT / "tests/media/sample.mp4")
    d.sh(f"am force-stop {d.package}")
    d.launch()
    if d.has("^Download$", 10):
        d.tap("^Download$")
    d.tap("^sample")
    d.playing()
    d.shot("playing")
    d.key("KEYCODE_BACK")


def kept(d):
    d.find("^Download$|^sample")


def arabic(d):
    d.find("[\u0600-\u06ff]")
