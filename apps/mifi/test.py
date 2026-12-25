import pathlib, sys
sys.path.insert(0, str(pathlib.Path(__file__).parent))
import fake_router


def fill(d, password):
    d.tap("password", among=("hint",))
    d.type(password)
    d.key("KEYCODE_BACK")


def main(d):
    fake_router.start()
    box = d.find("^Router address$", among=("hint",))
    d.tap(box)
    d.key("KEYCODE_MOVE_END")
    d.sh("input keyevent " + "KEYCODE_DEL " * 20)
    d.type("10.0.2.2:8099")
    fill(d, "wrong")
    d.tap("^Connect$")
    d.find("refused the password", wait=30)
    d.tap("password", among=("hint",))
    d.key("KEYCODE_MOVE_END")
    d.sh("input keyevent " + "KEYCODE_DEL " * 10)
    d.type("example")
    d.key("KEYCODE_BACK")
    d.tap("^Connect$")
    d.find("^64%$", wait=30)
    d.shot("router")
    d.scroll_to("Your bundle is ready")
    d.tap(d.scroll_to("^Restart the router$"))
    d.tap("^Restart the router$", among=("text",))
    d.find("is restarting", wait=20)
    if ("reboot", 0) not in fake_router.seen:
        raise AssertionError("the router was not told to restart")


def kept(d):
    # the password was kept, encrypted: it opens without asking again
    d.find("^64%$", wait=30)
    if "example" in d.sh("logcat -d | grep -i nextapps.mifi | grep -i password; true"):
        raise AssertionError("the password is in the log")


def arabic(d):
    d.find("البطارية", wait=30)
