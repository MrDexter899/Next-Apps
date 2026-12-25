import time


def main(d):
    # the first run asks for the start date by itself
    d.tap("^OK$")
    d.find("Report")
    d.shot("settings")
    # change one day by hand: today becomes Vacation, for this day only
    d.swipe_up()
    d.tap("Change a day$")
    d.tap("^OK$")
    d.tap("^Vacation$", among=("text",))
    d.tap("Only this day")
    d.find("this day only")
    d.swipe_up()
    d.tap("Add the widget")
    d.tap("Add automatically|Add to home screen|^Add$")
    d.key("KEYCODE_HOME")
    d.find("^Sun$")
    d.find("^Vacation$", among=("text",))


def kept(d):
    d.swipe_up()
    d.find("this day only")


def arabic(d):
    d.find("الإعدادات")
    d.find("استلام")


def widget_light_dark(d):
    d.key("KEYCODE_HOME")
    for night in (False, True):
        d.night(night)
        time.sleep(2)
        d.find("^Sun$|^حد$")
        d.shot("widget-dark" if night else "widget-light")
    month = d.find(r"20\d\d")["text"]
    d.tap("^\u203a$")
    if d.find(r"20\d\d")["text"] == month:
        raise AssertionError("the arrow did not change the month")
