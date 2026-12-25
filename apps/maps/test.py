import time


def main(d):
    """Gets the small world map, then shows a place that another app sends."""
    d.sh(f"pm grant {d.package} android.permission.ACCESS_FINE_LOCATION; pm grant {d.package} android.permission.ACCESS_COARSE_LOCATION", check=False)
    d.tap("^Download$", among=("text",))
    for _ in range(40):
        time.sleep(5)
        if not d.has("^Download the world|^Cancel$|%$"): break
    d.show(); d.shot("map")
    d.sh(f"am start -W -a android.intent.action.VIEW -d 'geo:48.8584,2.2945?q=48.8584,2.2945(Example%20Point)' {d.package}")
    time.sleep(6)
    d.show()
    d.shot("place")
    d.find("Example Point", wait=30)


def kept(d):
    d.show()


def arabic(d):
    d.find("[\u0600-\u06ff]")
