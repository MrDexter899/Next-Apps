import time


def main(d):
    d.grant("POST_NOTIFICATIONS")
    # a short, free film, opened the way a link from another app opens
    d.sh(f"am start -W -a android.intent.action.VIEW -d 'https://media.ccc.de/v/37c3-11784-opening_ceremony' {d.package}")
    time.sleep(10)
    d.show()
    d.shot("link")
    d.launch()
    if d.has("Keep Android Open", 5): d.tap("^OK$")
    if d.has("Search", 5): d.tap("Search")
    d.type("big buck bunny")
    d.key("KEYCODE_ENTER")
    d.find("Bunny", wait=40, among=("text",))
    time.sleep(3)
    d.show()
    d.shot("results")


def kept(d):
    d.show()


def arabic(d):
    d.find("[\u0600-\u06ff]")
