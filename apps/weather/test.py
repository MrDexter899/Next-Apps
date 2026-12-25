import time


def main(d):
    d.tap("City name", among=("text", "hint"))
    d.type("Springfield")
    d.tap("^Search$")
    d.find("Tap your city", wait=30)
    d.tap("^Springfield\n", among=("text",))
    d.find("Humidity", wait=30)
    d.shot("chosen")
    d.tap(d.scroll_to("Add the widget"))
    d.tap("Add automatically|Add to home screen|^Add$")
    d.key("KEYCODE_HOME")
    d.find("Humidity")


def kept(d):
    d.find("^Springfield$", among=("text",))


def arabic(d):
    d.find("الرطوبة")
    d.find("اسم المدينة")


def widget_light_dark(d):
    d.key("KEYCODE_HOME")
    for night in (False, True):
        d.night(night)
        time.sleep(2)
        d.find("^Springfield$")
        d.shot("widget-dark" if night else "widget-light")
