import sys, time


def main(d):
    sys.path.insert(0, str(ROOT / "tests"))
    import web
    url = web.serve(ROOT / "tests/media", 8098) + "/sample.mp4"
    d.grant("POST_NOTIFICATIONS")
    # in the background, because its sheet with the choices crashes the emulator itself
    d.sh(f"am start -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT '{url}' --es TYPE video --ez BACKGROUND true {d.package}")
    end = time.time() + 180
    while time.time() < end:
        found = d.sh("find /sdcard/Download /sdcard/Movies -name '*sample*' -size +20k", check=False).strip()
        if found:
            print("  saved:", found)
            return
        time.sleep(4)
    d.show()
    d.shot("no-file")
    raise AssertionError("the file was not saved")


def kept(d):
    d.show()


def arabic(d):
    # the welcome page itself is not translated by the original
    d.tap(d.scroll_to("Get started"))
    d.show()
    d.find("[\u0600-\u06ff]")
