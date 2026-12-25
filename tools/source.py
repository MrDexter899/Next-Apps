#!/usr/bin/env python3
"""Makes the store's source: a signed list of apps, in the F-Droid index format (version 1).

  source.py <apks dir> <out dir> --address URL [--mirror URL]
Signing: NEXT_INDEX_KEYSTORE (file) and NEXT_INDEX_PASSWORD (environment). The alias is "index".
"""
import argparse, hashlib, json, os, pathlib, re, shutil, subprocess, sys, time, zipfile
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import report
ROOT = pathlib.Path(__file__).resolve().parent.parent


def signer(apk):
    """The certificate that signed the APK, as (sha256, the odd md5 that F-Droid uses)."""
    tool = pathlib.Path(report.aapt2()).with_name("apksigner")
    text = subprocess.check_output([str(tool), "verify", "--min-sdk-version", "24", "--print-certs-pem", str(apk)], text=True)
    pems = re.findall(r"-----BEGIN CERTIFICATE-----(.*?)-----END CERTIFICATE-----", text, re.S)
    if len(set(pems)) != 1:
        raise SystemExit(f"{apk}: expected one signer")
    import base64
    der = base64.b64decode("".join(pems[0].split()))
    return hashlib.sha256(der).hexdigest(), hashlib.md5(der.hex().encode()).hexdigest()


def sdk(apk):
    text = subprocess.check_output([report.aapt2(), "dump", "badging", str(apk)], text=True, errors="replace")
    get = lambda k: int((re.search(rf"^{k}:'(\d+)'", text, re.M) or [0, "0"])[1])
    return get("(?:minSdkVersion|sdkVersion)"), get("targetSdkVersion")


def main():
    a = argparse.ArgumentParser()
    a.add_argument("apks"); a.add_argument("out"); a.add_argument("--address", required=True)
    a = a.parse_args()
    out = pathlib.Path(a.out); out.mkdir(parents=True, exist_ok=True)
    configs = {c["package"]: c for c in (json.loads(p.read_text()) for p in (ROOT / "apps").glob("*/app.json"))}
    apps, packages, now = {}, {}, int(time.time() * 1000)
    for apk in sorted(pathlib.Path(a.apks).glob("*.apk")):
        info = report.badging(apk)
        name = info["package"]
        cfg = configs.get(name) or configs.get(name.removesuffix(".test"))
        if not cfg:
            raise SystemExit(f"{apk.name}: {name} is not one of the family")
        sha, md5 = signer(apk)
        low, target = sdk(apk)
        added = int(apk.stat().st_mtime * 1000)
        file = f"{name}_{info['versionCode']}.apk"
        shutil.copy2(apk, out / file)
        packages.setdefault(name, []).append({
            "packageName": name, "versionName": info["versionName"], "versionCode": info["versionCode"], "added": added,
            "size": apk.stat().st_size, "minSdkVersion": low, "targetSdkVersion": target, "apkName": file,
            "hash": hashlib.sha256(apk.read_bytes()).hexdigest(), "hashType": "sha256", "sig": md5, "signer": sha,
            "uses-permission": [[p, None] for p in info["permissions"]], "nativecode": info["abis"]})
        up = cfg.get("upstream")
        icon = out / name / "en-US/icon.png"
        icon.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy(ROOT / "look/icons" / cfg["id"] / "icon.png", icon)
        (out / "icons").mkdir(exist_ok=True)
        shutil.copy(icon, out / "icons" / f"{name}.png")
        text = cfg["summary"] + (f"\nMade from {up['name']} by {up['author']}." if up else "")
        old = apps.get(name, {})
        apps[name] = {
            "packageName": name, "name": info["label"] or cfg["name"], "summary": cfg["summary"], "description": text, "icon": f"{name}.png",
            "license": cfg["licence"], "sourceCode": "https://github.com/MrDexter899/Next-Apps",
            "webSite": f"https://github.com/{up['repo']}" if up else "", "categories": ["Next Apps"],
            "added": min(added, old.get("added", added)), "lastUpdated": max(added, old.get("lastUpdated", 0)),
            "suggestedVersionCode": str(max(info["versionCode"], int(old.get("suggestedVersionCode", 0)))),
            "localized": {"en-US": {"name": info["label"] or cfg["name"], "summary": cfg["summary"], "description": text, "icon": "icon.png"}}}
    for versions in packages.values():
        versions.sort(key=lambda v: -v["versionCode"])
        if len({v["signer"] for v in versions}) != 1:
            raise SystemExit("two signers for " + versions[0]["packageName"])
    index = {"repo": {"timestamp": now, "version": 21, "name": "Next Apps", "icon": "icon.png", "address": a.address,
                      "description": "The Next family.", "mirrors": []},
             "requests": {"install": [], "uninstall": []}, "apps": [apps[k] for k in sorted(apps)], "packages": packages}
    jar = out / "index-v1.jar"
    with zipfile.ZipFile(jar, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("index-v1.json", json.dumps(index, ensure_ascii=False))
    subprocess.run(["jarsigner", "-keystore", os.environ["NEXT_INDEX_KEYSTORE"], "-storepass:env", "NEXT_INDEX_PASSWORD",
                    "-digestalg", "SHA-256", "-sigalg", "SHA256withRSA", str(jar), "index"], check=True, stdout=subprocess.DEVNULL)
    print(f"{len(apps)} apps, {sum(map(len, packages.values()))} versions")


if __name__ == "__main__":
    main()
