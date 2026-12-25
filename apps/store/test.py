import os, pathlib, re, subprocess, sys, tempfile, time

PORT = 8096


def tiny(folder, version, key):
    """A made-up empty app that carries the name of a family member."""
    home = os.environ["ANDROID_HOME"]
    kit = sorted(pathlib.Path(home).glob("build-tools/*"), key=lambda p: [int(x) if x.isdigit() else 0 for x in p.name.split(".")])[-1]
    jar = sorted(pathlib.Path(home).glob("platforms/android-3*/android.jar"))[-1]
    (folder / "m.xml").write_text(
        '<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="nextapps.rotation.test" '
        f'android:versionCode="{version}" android:versionName="{version}.0"><uses-sdk android:minSdkVersion="26" android:targetSdkVersion="34"/>'
        '<application android:hasCode="false" android:label="Next Rotation Example"/></manifest>')
    raw, out = folder / "raw.apk", folder / "apks" / f"r{version}.apk"
    out.parent.mkdir(exist_ok=True)
    subprocess.run([kit / "aapt2", "link", "-o", raw, "--manifest", folder / "m.xml", "-I", jar], check=True)
    subprocess.run([kit / "apksigner", "sign", "--ks", key, "--ks-pass", "pass:throwaway", "--out", out, raw], check=True)


def make_key(path, alias):
    subprocess.run(["keytool", "-genkeypair", "-keystore", path, "-storetype", "PKCS12", "-storepass", "throwaway", "-alias", alias,
                    "-keyalg", "RSA", "-keysize", "2048", "-dname", "CN=THROWAWAY TEST KEY"], check=True, capture_output=True)
    text = subprocess.check_output(["keytool", "-list", "-v", "-keystore", path, "-storepass", "throwaway"], text=True)
    return next(l.split("SHA256:")[1].strip().replace(":", "") for l in text.splitlines() if "SHA256:" in l)


def source(folder, key):
    env = os.environ | {"NEXT_INDEX_KEYSTORE": str(key), "NEXT_INDEX_PASSWORD": "throwaway"}
    subprocess.run([sys.executable, ROOT / "tools/source.py", folder / "apks", folder / "site/fdroid/repo",
                    "--address", f"http://10.0.2.2:{PORT}/fdroid/repo"], check=True, env=env)


def main(d):
    """A made-up source: the store adds it, checks its signature, installs an app from it and updates it."""
    sys.path.insert(0, str(ROOT / "tests"))
    import web
    folder = pathlib.Path(tempfile.mkdtemp())
    app_key, index_key, thief = folder / "app.p12", folder / "index.p12", folder / "thief.p12"
    make_key(app_key, "app"); make_key(thief, "index")
    mark = make_key(index_key, "index")
    tiny(folder, 1, app_key); source(folder, index_key)
    web.serve(folder / "site", PORT)
    d.grant("POST_NOTIFICATIONS")
    d.sh(f"appops set {d.package} REQUEST_INSTALL_PACKAGES allow", check=False)
    d.sh(f"dumpsys deviceidle whitelist +{d.package}", check=False)
    d.launch(); d.show()
    for _ in range(14):
        if not d.has("Setup: ", 3): break
        d.tap("^Ignore$|^Next$|and start!$")
    d.show(); d.shot("first")

    d.sh(f"am start -W -a android.intent.action.VIEW -d 'fdroidrepo://10.0.2.2:{PORT}/fdroid/repo?fingerprint={mark}' {d.package}")
    d.find("Fingerprint", wait=20)
    d.tap("^https://10.0.2.2")  # a real source uses https, this made-up one cannot
    d.fill(0, f"http://10.0.2.2:{PORT}/fdroid/repo")
    d.tap("^Save$"); d.tap("^Save$")
    d.shot("add-source")
    d.tap("^Enable$"); time.sleep(5)

    def installed():
        found = re.search(r"versionCode=(\d+)", d.sh("dumpsys package nextapps.rotation.test", check=False))
        return int(found[1]) if found else 0

    def sync():
        d.sh(f"am force-stop {d.package}"); d.launch()
        d.tap("Sync repositories", wait=20); time.sleep(12)
        d.sh(f"am start -W -a android.intent.action.VIEW -d 'market://details?id=nextapps.rotation.test' {d.package}"); time.sleep(4)
        d.show()

    def press(button, version):
        if installed() == version: print("  the store updated it by itself to", version); return
        d.tap(button, wait=30)
        for _ in range(12):
            if installed() == version: print("  installed version", version); return
            n = d.has("^Install$|^Update$|^OK$", 1)  # Android asks too
            if n and "installer" in n.get("package", ""): d.tap(n)
            time.sleep(2)
        d.show(); d.shot(f"version-{version}")
        raise AssertionError(f"version {version} was not installed")

    sync(); d.shot("app-page"); press("^Install$", 1)
    tiny(folder, 2, app_key); source(folder, index_key)
    sync(); press("^Update$", 2)
    # somebody who can change the files of the source, but has no key
    tiny(folder, 3, app_key); source(folder, thief)
    sync(); d.shot("stolen-source")
    if d.has("^Update$", 5) or installed() != 2: raise AssertionError("the store believed a source that was signed with another key")


def kept(d):
    d.show()


def arabic(d):
    d.find("[\u0600-\u06ff]")
