import pathlib, time

# Aegis' own example backup (GPL-3.0), password "test". Every code in it is made up.
BACKUP = pathlib.Path(__file__).with_name("example-backup.json")


def main(d):
    d.push(BACKUP)
    d.tap("Import Aegis vault")
    d.pick(BACKUP.name)
    d.find("password", wait=20)
    d.tap("text_input|edit_?text|^Password$")
    d.type("test")
    d.key("KEYCODE_ENTER")
    time.sleep(3)
    d.show()
    if d.has("^OK$|^Unlock$"):
        d.tap("^OK$|^Unlock$")
    if d.has("Setup completed", 5):
        d.tap("btnNext|^Next$|^Finish$")
    d.find("Deno", wait=30)
    d.shot("codes")
    if "android.permission.INTERNET" in d.sh(f"dumpsys package {d.package}"):
        raise AssertionError("Next Auth has internet access")


def kept(d):
    d.tap("text_password|^Password$")
    d.type("test")
    d.key("KEYCODE_ENTER")
    d.find("Deno", wait=30)


def arabic(d):
    d.shot("arabic-main")
    d.find("[\u0600-\u06ff]")
