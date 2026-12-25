def main(d):
    d.grant("READ_MEDIA_AUDIO", "POST_NOTIFICATIONS", "READ_EXTERNAL_STORAGE", "BLUETOOTH_CONNECT")
    d.push(ROOT / "tests/media/sample.mp3")
    # opens a song the way a file manager does, before the first-start questions
    uri = d.sh("content query --uri content://media/external/audio/media --projection _id --where \"_display_name='sample.mp3'\"").strip().split("=")[-1]
    d.sh(f"am start -W -a android.intent.action.VIEW -t audio/mpeg --grant-read-uri-permission -d content://media/external/audio/media/{uri} {d.package}")
    d.playing()
    d.show()
    d.shot("playing")


def kept(d):
    d.show()


def arabic(d):
    d.find("[\u0600-\u06ff]")
