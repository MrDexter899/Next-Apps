#!/usr/bin/env python3
"""device_test.py <app> <signed test apk> <shots dir> [--old older.apk]
Installs, opens in English and Arabic, does the app's main job, then updates over it."""
import argparse, importlib.util, json, pathlib, sys, traceback
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from device import Device, Fail

ROOT = pathlib.Path(__file__).resolve().parent.parent
a = argparse.ArgumentParser()
a.add_argument("app"); a.add_argument("apk"); a.add_argument("shots"); a.add_argument("--old")
a = a.parse_args()
cfg = json.loads((ROOT / "apps" / a.app / "app.json").read_text())
d = Device(cfg["package"] + ".test", a.shots)
spec = importlib.util.spec_from_file_location("app_test", ROOT / "apps" / a.app / "test.py")
mod = importlib.util.module_from_spec(spec); spec.loader.exec_module(mod)
mod.ROOT, mod.OLD, mod.APK = ROOT, a.old, a.apk
failed = []


def step(name, call):
    try:
        call(); print(f"PASS {name}", flush=True)
    except Exception as e:
        failed.append(name); print(f"FAIL {name}: {e}", flush=True)
        if not isinstance(e, Fail): traceback.print_exc()
        try: d.shot("fail-" + name.replace(" ", "-"))
        except Exception: pass


def update():
    d.install(a.apk, "-r")
    d.launch()
    if hasattr(mod, "kept"): mod.kept(d)


def arabic():
    d.language("ar"); d.launch(); d.shot("arabic"); d.show()
    mod.arabic(d)


d.sh("settings put global window_animation_scale 0; settings put global transition_animation_scale 0; settings put global animator_duration_scale 0")
d.adb("logcat", "-c")
step("install", lambda: d.install(a.old or a.apk))
step("open", lambda: (d.launch(), d.shot("english"), d.show()))
step("main job", lambda: mod.main(d))
step("update keeps data", update)
step("arabic", arabic)
for name in ("widget_light_dark", "extra"):
    if hasattr(mod, name): step(name, lambda: getattr(mod, name)(d))
print("FAILED: " + ", ".join(failed) if failed else "ALL PASSED")
sys.exit(1 if failed else 0)
