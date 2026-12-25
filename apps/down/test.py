import sys, time


def main(d):
    sys.path.insert(0, str(ROOT / "tests"))
    import web
    url = web.serve(ROOT / "tests/media", 8098) + "/sample.mp4"
    d.grant("POST_NOTIFICATIONS")
    d.sh(f"am start -W -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT '{url}' {d.package}")
    time.sleep(15)
    d.show()
    d.shot("sheet")
    d.tap(d.last("^Download$"))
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
