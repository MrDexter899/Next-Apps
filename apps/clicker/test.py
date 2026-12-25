import time


def main(d):
    d.grant("POST_NOTIFICATIONS", "READ_MEDIA_AUDIO")
    time.sleep(5)
    d.show()
    d.shot("start")


def kept(d):
    d.show()


def arabic(d):
    d.find("[\u0600-\u06ff]")
