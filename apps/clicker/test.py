import re, time


def main(d):
    """Makes a simple scenario and starts it: its buttons must float over the other apps."""
    d.grant("POST_NOTIFICATIONS")
    d.sh(f"appops set {d.package} SYSTEM_ALERT_WINDOW allow")
    names = d.sh(f"cmd package query-services --brief --components -a android.accessibilityservice.AccessibilityService {d.package}", check=False).split()
    d.sh(f"settings put secure enabled_accessibility_services {names[-1]}; settings put secure accessibility_enabled 1")
    time.sleep(3)
    d.launch()
    d.tap("empty_create_button|id/add$")
    d.show()
    d.shot("new-scenario")
    d.tap("id/scenario_type_dumb")
    d.show()
    d.tap("button_save|^Save$|^Create$")
    time.sleep(2)
    d.show()
    # reading the screen pauses every accessibility service, this one too, so from here on only pictures and window lists
    start = d.find("button_start|^Start$")
    time.sleep(6)
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", start["bounds"]))
    d.sh(f"input tap {(x1 + x2) // 2} {(y1 + y2) // 2}")  # not d.tap: that one reads the screen afterwards
    time.sleep(8)
    d.shot("floating-buttons")
    # a floating window carries only the app's id, a normal page also has "/" and its name
    windows = re.findall(r"Window #\d+ Window\{\S+ \S+ (\S+)\}", d.sh("dumpsys window windows"))
    print("  windows:", windows)
    if d.package not in windows:
        raise AssertionError("the floating buttons did not appear")


def kept(d):
    d.find("id/scenario_name", wait=20)


def arabic(d):
    d.show()
