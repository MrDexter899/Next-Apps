import time


def main(d):
    d.grant("POST_NOTIFICATIONS", "READ_MEDIA_AUDIO")
    for _ in range(12):  # the welcome steps
        n = d.has("^Begin setup$|^Continue$|^Next$|^Skip|^Get started$|^Finish|^Done$|^Not now$", 4)
        if not n: break
        d.tap(n)
        time.sleep(1)
        d.show()
        if d.has("Sentry", 1): raise AssertionError("the question about crash reports is back")
    d.shot("home")
    d.sh(f"am start -W -a android.intent.action.VIEW -d 'https://music.youtube.com/search?q=beethoven' {d.package}")
    time.sleep(8)
    d.show()
    d.shot("search")


def kept(d):
    d.show()


def arabic(d):
    # this app keeps its language itself, so it is set in its own file
    d.adb("root"); time.sleep(3)
    folder = f"/data/data/{d.package}/shared_prefs"
    d.sh(f"am force-stop {d.package}; u=$(stat -c %u /data/data/{d.package}); mkdir -p {folder}; "
         f"echo '<map><string name=\"language\">ar</string></map>' > {folder}/app_locale.xml; chown -R $u:$u {folder}; restorecon -R {folder}")
    d.launch()
    d.show()
    d.find("[\u0600-\u06ff]")
