"""Small helper to drive an app on the emulator through adb."""
import os, pathlib, re, subprocess, time
import xml.etree.ElementTree as ET


class Fail(AssertionError):
    pass


class Device:
    def __init__(self, package, shots):
        self.package, self.shots = package, pathlib.Path(shots)
        self.shots.mkdir(parents=True, exist_ok=True)

    def adb(self, *args, check=True, text=True, timeout=120):
        r = subprocess.run(["adb", *map(str, args)], capture_output=True, text=text, timeout=timeout)
        if check and r.returncode:
            raise Fail(f"adb {' '.join(map(str, args))}: {r.stdout}{r.stderr}"[:600])
        return r.stdout

    def sh(self, command, check=True):
        return self.adb("shell", command, check=check)

    def install(self, apk, *flags):
        out = self.adb("install", *flags, apk, timeout=300)
        if "Success" not in out:
            raise Fail(out)

    def launch(self):
        activity = self.sh(f"cmd package resolve-activity --brief -c android.intent.category.LAUNCHER {self.package}").split()[-1]
        self.sh(f"am start -W --activity-clear-task -n '{activity}'")
        time.sleep(3)
        self.alive()

    def alive(self):
        crash = self.adb("logcat", "-d", "-b", "crash")
        if self.package in crash:
            raise Fail("crashed:\n" + crash[-3000:])
        if not self.sh(f"pidof {self.package}", check=False).strip():
            raise Fail("the app is not running: " + self.sh(f"dumpsys activity exit-info {self.package}", check=False)[:900])

    def nodes(self):
        for _ in range(6):
            self.sh("rm -f /sdcard/ui.xml; uiautomator dump /sdcard/ui.xml >/dev/null 2>&1", check=False)
            xml = self.sh("cat /sdcard/ui.xml", check=False)
            if xml.startswith("<?xml"):
                return [n.attrib for n in ET.fromstring(xml).iter("node")]
            time.sleep(1)
        raise Fail("cannot read the screen")

    def find(self, pattern, wait=12, among=None):
        """First node whose text, description or id matches the pattern."""
        end = time.time() + wait
        while True:
            nodes = self.nodes()
            for n in nodes:
                if any(re.search(pattern, n.get(k, ""), re.I) for k in (among or ("text", "content-desc", "resource-id", "hint"))):
                    return n
            if time.time() > end:
                seen = [n.get("text") or n.get("content-desc") for n in nodes]
                self.shot("not-found")
                raise Fail(f"not on screen: {pattern!r}; seen: {[s for s in seen if s][:40]}")
            time.sleep(1)

    def has(self, pattern, wait=0):
        try:
            return self.find(pattern, wait)
        except Fail:
            return None

    def last(self, pattern):
        """The last match on the screen: a button often repeats the words of the title above it."""
        self.find(pattern)
        return [n for n in self.nodes() if re.search(pattern, n.get("text") or n.get("content-desc", ""), re.I)][-1]

    def tap(self, target, wait=12, among=None):
        n = target if isinstance(target, dict) else self.find(target, wait, among)
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", n["bounds"]))
        self.sh(f"input tap {(x1 + x2) // 2} {(y1 + y2) // 2}")
        time.sleep(1.2)
        self.show()

    def fill(self, number, text):
        """Replaces what is in the first, second... text field on the screen."""
        fields = [n for n in self.nodes() if n.get("class", "").endswith("EditText")]
        self.tap(fields[number])
        self.key("KEYCODE_MOVE_END")
        self.sh("input keyevent " + "KEYCODE_DEL " * 64)
        self.type(text)

    def type(self, text):
        self.sh("input text '%s'" % text.replace(" ", "%s"))
        time.sleep(0.8)

    def key(self, code):
        self.sh(f"input keyevent {code}")
        time.sleep(0.8)

    def push(self, path, name=None):
        """Puts a file in Downloads and tells the phone about it."""
        name = name or pathlib.Path(path).name
        self.adb("push", path, f"/sdcard/Download/{name}")
        self.sh("content call --method scan_volume --uri content://media --arg external_primary", check=False)
        return name

    def pick(self, name):
        """Chooses a file in the phone's own file window."""
        if not self.has(f"^{re.escape(name)}$", 6):
            self.tap("Show roots")
            self.tap("^Downloads$", among=("text",))
        self.tap(f"^{re.escape(name)}$", among=("text",))

    def grant(self, *names):
        for n in names:
            self.sh(f"pm grant {self.package} android.permission.{n}", check=False)

    def ime(self):
        return next(x for x in self.sh("ime list -a -s").split() if x.startswith(self.package + "/"))

    def playing(self, wait=30):
        """True when the app's own player is running."""
        end = time.time() + wait
        while time.time() < end:
            text = self.sh("dumpsys media_session")
            for part in re.split(r"\n(?=\s{4}\S)", text):
                if f"package={self.package}" in part and re.search(r"state=(PLAYING|3)\b|PLAYING\(3\)", part):
                    return True
            time.sleep(2)
        raise Fail("nothing is playing")

    def swipe_up(self):
        w, h = map(int, re.findall(r"(\d+)x(\d+)", self.sh("wm size"))[-1])
        self.sh(f"input swipe {w // 2} {h * 7 // 10} {w // 2} {h * 3 // 10} 400")
        time.sleep(1)

    def scroll_to(self, pattern, tries=10):
        """Scrolls down until the thing is really on the screen, not only just under its edge."""
        height = int(re.findall(r"\d+x(\d+)", self.sh("wm size"))[-1])
        for _ in range(tries):
            n = self.has(pattern)
            if n:
                x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", n["bounds"]))
                if y2 > y1 and x2 > x1 and (y1 + y2) / 2 < height * 0.9:
                    time.sleep(0.8)  # the page may still be gliding
                    return self.find(pattern, 2)
            self.swipe_up()
        return self.find(pattern, 2)

    def language(self, tag):
        self.sh(f"cmd locale set-app-locales {self.package} --locales {tag}")
        self.sh(f"am force-stop {self.package}")

    def night(self, on):
        self.sh(f"cmd uimode night {'yes' if on else 'no'}")
        time.sleep(1)

    def show(self):
        """Prints what is on the screen, so a failed test can be understood from the log."""
        seen = [n.get("text") or n.get("content-desc") for n in self.nodes()]
        print("  on screen: " + " | ".join(s.replace("\n", " ")[:60] for s in seen if s)[:1500], flush=True)

    def shot(self, name):
        (self.shots / f"{name}.png").write_bytes(self.adb("exec-out", "screencap", "-p", text=False))
