import re, time


def main(d):
    d.grant("POST_NOTIFICATIONS", "READ_MEDIA_AUDIO")
    for _ in range(12):  # the welcome steps
        n = d.has("^Begin setup$|^Continue$|^Next$|^Skip|^Get started$|^Finish|^Done$|^Not now$|^No$|^Start listening", 4)
        if not n: break
        d.tap(n)
        time.sleep(1)
        d.show()
        if d.has("Sentry", 1): raise AssertionError("the question about crash reports is back")
    d.shot("home")
    d.sh(f"am start -W -a android.intent.action.VIEW -d 'https://music.youtube.com/search?q=beethoven' {d.package}")
    d.find("beethoven|moonlight|symphony|elise", wait=40, among=("text",))
    d.show(); d.shot("search")
    songs = [n for n in d.nodes() if re.search("beethoven|moonlight|symphony|elise", n.get("text", ""), re.I) and not n.get("class", "").endswith("EditText")]
    if not songs: raise AssertionError("the search found nothing")
    d.tap(songs[0]); time.sleep(15); d.shot("song")
    # YouTube often refuses the addresses of GitHub's computers, so playing is only told, not required
    print("  playing:", "state=3" in d.sh("dumpsys media_session") or "PLAYING" in d.sh("dumpsys media_session"))


def kept(d):
    d.show()
    if d.has("^Begin setup$", 3): raise AssertionError("it forgot the setup")


def arabic(d):
    # this app keeps its language itself, so it is set in its own file
    d.adb("root"); time.sleep(3)
    folder = f"/data/data/{d.package}/shared_prefs"
    d.sh(f"am force-stop {d.package}; u=$(stat -c %u /data/data/{d.package}); mkdir -p {folder}; "
         f"echo '<map><string name=\"language\">ar</string></map>' > {folder}/app_locale.xml; chown -R $u:$u {folder}; restorecon -R {folder}")
    d.launch()
    d.show()
    d.find("[\u0600-\u06ff]")
