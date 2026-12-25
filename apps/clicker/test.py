import time


def main(d):
    """Makes a simple scenario and starts it: its buttons must float over the other apps."""
    d.grant("POST_NOTIFICATIONS")
    d.sh(f"appops set {d.package} SYSTEM_ALERT_WINDOW allow")
    names = d.sh(f"cmd package query-services --brief -a android.accessibilityservice.AccessibilityService {d.package}", check=False).split()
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
    if not d.has("btn_play"):
        d.tap("button_start|^Start$")
    d.find("btn_play", wait=20)
    d.shot("floating-buttons")
    d.show()


def kept(d):
    d.find("id/scenario_name", wait=20)


def arabic(d):
    d.show()
