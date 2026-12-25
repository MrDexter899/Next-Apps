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
    x1, y1, x2, y2 = map(int, keys(d).groups())
    w, h = x2 - x1, y2 - y1

    def awake():
        """The search page hides the keyboard when its results come."""
        time.sleep(3)
        if "mInputShown=true" not in d.sh("dumpsys input_method"):
            d.tap("search_src_text|^q$", among=("resource-id", "text"))
            time.sleep(2)

    def press(x, y):
        awake()
        d.sh(f"input tap {x1 + int(w * x)} {y1 + int(h * y)}")
        time.sleep(0.6)

    first, globe = (0.05, 0.28), (0.295, 0.95)  # the first letter of the first row, and the language key
    press(*first)
    d.find("^q$", among=("text",))
    press(*globe)
    time.sleep(1)
    d.shot("arabic-keys")
    press(*first)
    d.show()
    d.find("[\u0600-\u06ff]", among=("text",))
    press(*globe)


def kept(d):
    d.show()


def arabic(d):
    d.find("[\u0600-\u06ff]")
