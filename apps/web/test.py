import time


def main(d):
    d.tap("Add a site")
    d.tap("^Name$", among=("hint",))
    d.type("Example")
    d.tap("^Address", among=("hint",))
    d.type("example.com")
    d.tap("^Save$")
    d.tap("^Example$", among=("text",))
    d.find("Example Domain", wait=40)
    d.shot("site")
    # the only link on that page leads away from the site, so it must leave the app
    d.tap("Learn more|More information")
    time.sleep(4)
    top = d.sh("dumpsys activity activities | grep -m1 -E 'topResumedActivity|mResumedActivity'")
    if d.package in top:
        raise AssertionError("an outside link stayed inside: " + top)
    # each site has a box of its own
    d.launch()
    d.tap("^Amazon$", among=("text",))
    time.sleep(8)
    d.shot("amazon")
    d.launch()
    d.tap("^Facebook$", among=("text",))
    time.sleep(8)
    d.shot("facebook")
    running = d.sh(f"ps -A -o NAME | grep {d.package}:site; true").split()
    if len(set(running)) < 2:
        raise AssertionError(f"sites share a process: {running}")
    d.launch()


def kept(d):
    d.scroll_to("^Example$")


def arabic(d):
    d.find("المواقع")
    d.find("ضيف موقع")
