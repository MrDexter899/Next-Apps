#!/usr/bin/env python3
"""Makes Next Web's list of tracker addresses from EasyList and EasyPrivacy (GPL-3.0, easylist.to)."""
import pathlib, re, urllib.request
BASE = "https://raw.githubusercontent.com/easylist/easylist/master/"
FILES = ["easyprivacy/easyprivacy_trackingservers.txt", "easyprivacy/easyprivacy_trackingservers_international.txt",
         "easyprivacy/easyprivacy_thirdparty.txt", "easylist/easylist_adservers.txt"]
names = {"google-analytics.com", "googletagmanager.com", "doubleclick.net", "googlesyndication.com", "connect.facebook.net"}
for f in FILES:
    text = urllib.request.urlopen(BASE + f, timeout=60).read().decode()
    names |= set(re.findall(r"^\|\|([a-z0-9.-]+\.[a-z]{2,})\^(?:\$third-party)?$", text, re.M))
if len(names) < 20000: raise SystemExit("the list is too short, something changed")
# a name whose parent is already there adds nothing
keep = sorted(n for n in names if not any(".".join(n.split(".")[i:]) in names for i in range(1, n.count("."))))
out = pathlib.Path(__file__).resolve().parent.parent / "own/web/src/main/assets/trackers.txt"
out.parent.mkdir(exist_ok=True)
out.write_text("# Tracker and advert addresses from EasyList and EasyPrivacy, GPL-3.0, https://easylist.to\n" + "\n".join(keep) + "\n")
print(len(keep), "addresses")
