import re, time


def keys(d):
    """The place of the keyboard on the screen."""
    text = d.sh("dumpsys window InputMethod")
    m = re.search(r"touchable region=SkRegion\(\((\d+),(\d+),(\d+),(\d+)\)", text) or re.search(r"mGivenContentInsets=\[(\d+),(\d+)\]", text)
    print("  keyboard:", m[0] if m else text[-1500:])
    return m


def field(d):
    d.sh("am start -W -a android.settings.SETTINGS")
    d.tap("Search settings")
    time.sleep(3)


def main(d):
    d.sh(f"ime enable {d.ime()}"); d.sh(f"ime set {d.ime()}")
    field(d)
    d.shot("english-keys")
    keys(d)
    print("  subtypes:", re.findall(r"locale=\S+|mSubtypeLocale=\S+", d.sh("dumpsys input_method"))[:20])


def kept(d):
    d.show()


def arabic(d):
    d.find("[\u0600-\u06ff]")
