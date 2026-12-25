#!/usr/bin/env python3
"""Lists what an APK can do and who it talks to, and compares it with what was accepted.

  report.py <app> <apk> [--libraries libraries.txt] [--json out] [--md out] [--accept]

Exit 0: nothing new. Exit 4: something new, hold the update. Exit 5: a hard rule is broken.
"""
import argparse, json, os, pathlib, re, struct, subprocess, sys, zipfile

ROOT = pathlib.Path(__file__).resolve().parent.parent
TRACKERS = {  # name: (class prefix, library prefix)
    "Sentry": ("Lio/sentry/", "io.sentry:"), "ACRA": ("Lorg/acra/", "ch.acra:"),
    "Firebase Analytics": ("Lcom/google/firebase/analytics", "com.google.firebase:firebase-analytics"),
    "Crashlytics": ("Lcom/google/firebase/crashlytics", "com.google.firebase:firebase-crashlytics"),
    "Google Analytics": ("Lcom/google/android/gms/measurement", "com.google.android.gms:play-services-measurement"),
    "Google Ads": ("Lcom/google/android/gms/ads", "com.google.android.gms:play-services-ads"),
    "Google DataTransport": ("Lcom/google/android/datatransport", "com.google.android.datatransport:"),
    "Facebook": ("Lcom/facebook/appevents", "com.facebook.android:"), "AppsFlyer": ("Lcom/appsflyer/", "com.appsflyer:"),
    "Adjust": ("Lcom/adjust/sdk", "com.adjust.sdk:"), "Amplitude": ("Lcom/amplitude/", "com.amplitude:"),
    "Mixpanel": ("Lcom/mixpanel/", "com.mixpanel.android:"), "Bugsnag": ("Lcom/bugsnag/", "com.bugsnag:"),
    "Matomo": ("Lorg/matomo/", "com.github.matomo-org:"), "Countly": ("Lly/count/", "ly.count.android:"),
    "PostHog": ("Lcom/posthog/", "com.posthog:"), "OneSignal": ("Lcom/onesignal/", "com.onesignal:"),
    "Flurry": ("Lcom/flurry/", "com.flurry."), "Unity Ads": ("Lcom/unity3d/ads", "com.unity3d.ads:"),
    "AppLovin": ("Lcom/applovin/", "com.applovin:"), "ironSource": ("Lcom/ironsource/", "com.ironsource"),
    "Umeng": ("Lcom/umeng/", "com.umeng"), "Instabug": ("Lcom/instabug/", "com.instabug"),
    "New Relic": ("Lcom/newrelic/", "com.newrelic"), "App Center": ("Lcom/microsoft/appcenter", "com.microsoft.appcenter:"),
    "Segment": ("Lcom/segment/", "com.segment"), "Branch": ("Lio/branch/", "io.branch"),
    "AppMetrica": ("Lio/appmetrica/", "io.appmetrica"), "Yandex": ("Lcom/yandex/metrica", "com.yandex.android:mobmetrica"),
    "Huawei Analytics": ("Lcom/huawei/hms/analytics", "com.huawei.hms:hianalytics"), "Braze": ("Lcom/braze/", "com.braze"),
    "InMobi": ("Lcom/inmobi/", "com.inmobi"), "Vungle": ("Lcom/vungle/", "com.vungle"), "Kochava": ("Lcom/kochava/", "com.kochava"),
    "CleverTap": ("Lcom/clevertap/", "com.clevertap"), "Datadog": ("Lcom/datadog/", "com.datadoghq"),
    "Embrace": ("Lio/embrace/", "io.embrace"), "Bugly": ("Lcom/tencent/bugly", "com.tencent.bugly"),
}
TRACKER_HOSTS = ("sentry.io", "crashlytics.com", "app-measurement.com", "google-analytics.com", "doubleclick.net",
                 "appsflyer.com", "amplitude.com", "mixpanel.com", "bugsnag.com", "posthog.com", "graph.facebook.com",
                 "flurry.com", "onesignal.com", "adjust.com", "applovin.com", "umeng.com", "branch.io", "googlesyndication.com")
# XML names and documentation links written inside libraries. Nothing is ever sent there.
NOT_CONTACTED = re.compile(r"(^|\.)(w3\.org|xmlpull\.org|xml\.org|example\.(com|org|net)|ns\.adobe\.com|schemas\.(android|microsoft)\.com|"
                           r"schemas\.xmlsoap\.org|issuetracker\.google\.com|goo\.gle|developer\.android\.com|youtrack\.jetbrains\.com|"
                           r"kotlinlang\.org|apache\.org|json\.org|purl\.org)$")
HOST = re.compile(rb"(?:https?|wss?|udp|ftp)://([A-Za-z0-9-]+(?:\.[A-Za-z0-9-]+)*\.[A-Za-z]{2,24})(?![A-Za-z0-9.-]*@)")
AAPT = "aapt2"


def aapt2():
    home = os.environ.get("ANDROID_HOME", "")
    found = sorted(pathlib.Path(home).glob("build-tools/*/aapt2")) if home else []
    return str(found[-1]) if found else AAPT


def dex_strings(data):
    if data[:4] != b"dex\n":
        return
    size, offset = struct.unpack_from("<II", data, 56)
    for i in range(size):
        p = struct.unpack_from("<I", data, offset + 4 * i)[0]
        while data[p] & 0x80:
            p += 1
        p += 1
        yield data[p:data.index(b"\0", p)]


def scan(apk):
    hosts, classes, urls = set(), set(), set()
    with zipfile.ZipFile(apk) as z:
        for info in z.infolist():
            name = info.filename
            if name.endswith(".dex"):
                for s in dex_strings(z.read(info)):
                    if s[:1] == b"L":
                        classes.add(s.decode("utf-8", "replace"))
                    hosts.update(m.decode().lower() for m in HOST.findall(s))
            elif name.startswith("lib/") or (name.startswith("assets/") and info.file_size < 40_000_000) or name == "resources.arsc":
                hosts.update(m.decode().lower() for m in HOST.findall(z.read(info)))
    return classes, {h for h in hosts if not NOT_CONTACTED.search(h)}


NAME, PERMISSION, READ, WRITE, DEBUGGABLE, AUTHORITIES = "01010003", "01010006", "01010007", "01010008", "0101000f", "01010018"


def manifest(tree):
    """Reads the manifest the way Android does: by tag and by the number of each attribute, never by a tool's summary.

    Returns (permissions, special access, authorities, debuggable, odd). Odd things have no honest reason, so they stop the app."""
    elements, odd, asks = [], [], None
    for line in tree.splitlines():
        if m := re.match(r"(\s*)E: (\S+)", line):
            tag, depth = m[2].split(":")[-1], len(m[1])
            if asks is not None and depth <= asks: asks = None
            # inside <queries> an app only names the apps it wants to see
            elements.append(("queries/" + tag if asks is not None else tag, {}))
            if tag == "queries": asks = depth
        elif elements and (m := re.match(r"\s*A: [^\s=]*\(0x([0-9a-f]{8})\)=(.*)", line)):
            quoted = re.match(r'"(.*?)"(?: \(Raw:|$)', m[2])
            elements[-1][1].setdefault(m[1], quoted[1] if quoted else "=" + m[2].split(" ")[0])
    permissions, services, authorities, debuggable = set(), set(), set(), False
    for tag, values in elements:
        if tag.startswith("uses-permission"):
            name = values.get(NAME, "=")
            if tag not in ("uses-permission", "uses-permission-sdk-23"):
                odd.append(f"a permission in a tag that hides it ({tag} {name})")
            if name.startswith("="):
                odd.append("a permission without a readable name")
            permissions.add(name)
        if values.get(DEBUGGABLE, "=false") != "=false":
            debuggable = True
        for key in (PERMISSION, READ, WRITE):
            guard = values.get(key, "")
            if guard.startswith("="):
                odd.append(f"a hidden guard on a {tag}")
            if key == PERMISSION and guard.startswith("android.permission.BIND_"):
                services.add(guard)
        if not tag.startswith("queries/"): authorities.update(a for a in values.get(AUTHORITIES, "").split(";") if a and not a.startswith("="))
    return sorted(permissions), sorted(services), sorted(authorities), debuggable, sorted(set(odd))


def badging(apk):
    text = subprocess.check_output([aapt2(), "dump", "badging", str(apk)], text=True, errors="replace")
    pkg = re.match(r"package: name='([^']+)' versionCode='(\d+)' versionName='([^']*)'", text)
    label = re.search(r"application-label:'([^']*)'", text)
    abis = re.search(r"native-code: (.*)", text)
    tree = subprocess.check_output([aapt2(), "dump", "xmltree", "--file", "AndroidManifest.xml", str(apk)], text=True, errors="replace")
    perms, services, authorities, debuggable, odd = manifest(tree)
    debuggable = debuggable or bool(re.search(r"^application-debuggable", text, re.M))
    return {"package": pkg[1], "versionCode": int(pkg[2]), "versionName": pkg[3], "label": label[1] if label else "",
            "permissions": perms, "authorities": authorities, "services": services, "debuggable": debuggable, "odd": odd,
            "abis": re.findall(r"'([^']+)'", abis[1]) if abis else []}


def make(apk, libraries):
    classes, hosts = scan(apk)
    libs = [l.strip() for l in open(libraries)] if libraries else []
    info = badging(apk)
    own = info["package"].removesuffix(".test")
    # a permission named after the package itself guards the app's own parts
    info["permissions"] = sorted(p.replace(info["package"], own) for p in info["permissions"])
    trackers = {n for n, (c, l) in TRACKERS.items()
                if any(k.startswith(c) for k in classes) or any(x.startswith(l) for x in libs)}
    trackers |= {f"address {h}" for h in hosts if any(h == t or h.endswith("." + t) for t in TRACKER_HOSTS)}
    info["authorities"] = sorted(a.replace(info["package"], own) for a in info["authorities"])
    return info | {"trackers": sorted(trackers), "hosts": sorted(hosts), "libraries": sorted({":".join(l.split(":")[:2]) for l in libs if l})}


def compare(cfg, rep, accepted):
    broken, new = [], []
    if cfg.get("noInternet"):
        for p in ("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE"):
            if p in rep["permissions"]:
                broken.append(f"asks for {p}, which is never allowed in {cfg['name']}")
    if rep["trackers"]:
        broken.append("trackers found: " + ", ".join(rep["trackers"]))
    broken += rep.get("odd", [])
    if rep["debuggable"]:
        broken.append("the app is debuggable")
    foreign = [a for a in rep["authorities"] if not a.startswith(cfg["package"])]
    if foreign:
        broken.append("uses an id of the original app, so both cannot be installed: " + ", ".join(foreign))
    for key, word in (("permissions", "new permission"), ("services", "new special access"), ("hosts", "new address"), ):
        new += [f"{word}: {x}" for x in rep[key] if x not in accepted.get(key, [])]
    return broken, new


def markdown(cfg, rep, broken, new):
    short = lambda p: p.removeprefix("android.permission.")
    lines = [f"### {cfg['name']} {rep['versionName']}", "",
             f"- Package: `{rep['package']}` ({rep['versionCode']}), {', '.join(rep['abis']) or 'no native code'}",
             f"- Trackers: **{len(rep['trackers'])}** {', '.join(rep['trackers'])}",
             f"- Permissions ({len(rep['permissions'])}): {', '.join(map(short, rep['permissions'])) or 'none'}",
             f"- Special access: {', '.join(map(short, rep['services'])) or 'none'}",
             f"- Addresses in the code ({len(rep['hosts'])}): {', '.join(rep['hosts']) or 'none'}"]
    lines += [f"- ❌ {b}" for b in broken] + [f"- ⚠️ {n}" for n in new]
    return "\n".join(lines) + "\n"


def main():
    a = argparse.ArgumentParser()
    a.add_argument("app"); a.add_argument("apk"); a.add_argument("--libraries"); a.add_argument("--json"); a.add_argument("--md")
    a.add_argument("--accept", action="store_true", help="save this APK as the accepted state")
    a = a.parse_args()
    folder = ROOT / "apps" / a.app
    cfg = json.loads((folder / "app.json").read_text())
    accepted_file = folder / "accepted.json"
    accepted = json.loads(accepted_file.read_text()) if accepted_file.exists() else {}
    rep = make(a.apk, a.libraries)
    if a.accept:
        accepted = {k: rep[k] for k in ("permissions", "services", "hosts")}
        accepted_file.write_text(json.dumps(accepted, indent=1) + "\n")
    broken, new = compare(cfg, rep, accepted)
    rep |= {"broken": broken, "new": new}
    text = markdown(cfg, rep, broken, new)
    if a.json: pathlib.Path(a.json).write_text(json.dumps(rep, indent=1))
    if a.md: pathlib.Path(a.md).write_text(text)
    print(text)
    sys.exit(5 if broken else 4 if new else 0)


if __name__ == "__main__":
    main()
