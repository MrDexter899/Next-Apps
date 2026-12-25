#!/usr/bin/env python3
"""Fetches the exact original commit of an app and puts the Next changes on top.

  prepare.py <app> --channel test|release --out <dir> [--tag T --commit C]

Stops with "DOES NOT FIT" when a change no longer matches the original.
"""
import argparse, json, pathlib, re, shutil, subprocess, sys
from xml.sax.saxutils import escape

ROOT = pathlib.Path(__file__).resolve().parent.parent
SOURCE_URL = "https://github.com/MrDexter899/Next-Apps"
ANDROID = 'xmlns:android="http://schemas.android.com/apk/res/android"'


class DoesNotFit(Exception):
    pass


def load(app):
    if not re.fullmatch(r"[a-z]+", app):
        raise SystemExit(f"bad app name: {app!r}")
    return json.loads((ROOT / "apps" / app / "app.json").read_text())


def run(*cmd, cwd=None):
    subprocess.run(cmd, cwd=cwd, check=True)


def fill(edits, label, channel):
    """Puts the app's label and the store's own address and fingerprint into the edits."""
    text = json.dumps(edits).replace("$label", label)
    if "$fingerprint" in text:
        f = ROOT / "trust/source-fingerprint.txt"
        known = f.read_text().strip() if f.exists() else ""
        if channel == "release" and not re.fullmatch(r"[0-9A-F]{64}", known):
            raise SystemExit("the store needs trust/source-fingerprint.txt first, see docs/KEYS.md")
        text = text.replace("$fingerprint", known)
    return json.loads(text)


def fetch(up, dest):
    """Checks out one commit by its full id, so a moved tag can never swap the code."""
    if not re.fullmatch(r"[0-9a-f]{40}", up["commit"]):
        raise SystemExit("commit must be a full 40-digit id")
    dest.mkdir(parents=True)
    run("git", "init", "-q", cwd=dest)
    run("git", "fetch", "-q", "--depth", str(up.get("depth", 1)),
        f"https://github.com/{up['repo']}.git", up["commit"], cwd=dest)
    run("git", "checkout", "-q", "FETCH_HEAD", cwd=dest)
    head = subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=dest, text=True).strip()
    if head != up["commit"]:
        raise SystemExit(f"got {head}, expected {up['commit']}")
    if up.get("submodules"):
        run("git", "submodule", "update", "-q", "--init", "--recursive", "--depth", "1", cwd=dest)


def apply_edits(edits, src):
    """Each edit must match the expected number of times, otherwise nothing is built."""
    for e in edits:
        path = src / e["file"]
        if e.get("delete"):
            if not path.exists():
                raise DoesNotFit(f"{e['file']} is gone")
            shutil.rmtree(path) if path.is_dir() else path.unlink()
            continue
        if not path.exists():
            raise DoesNotFit(f"{e['file']} is gone")
        text = path.read_text()
        want = e.get("count", 1)
        if "regex" in e:
            new, n = re.subn(e["regex"], e["to"], text, flags=re.M | re.S)
        else:
            n, new = text.count(e["find"]), text.replace(e["find"], e["to"])
        if n < 1 or want != "any" and n != want:
            raise DoesNotFit(f"{e['file']}: expected {want} match(es), found {n}: {(e.get('regex') or e['find'])[:80]!r}")
        path.write_text(new)


def replace_images(patterns, src, app):
    """Takes out every original icon and logo. Returns the ones to write in ours, as (kind, name)."""
    found = set()
    for pattern in patterns:
        kind, base = pattern.split("/")
        hits = [f for f in src.glob(f"**/res/{kind}*/{base}.*") if "/build/" not in str(f)]
        if not hits:
            raise DoesNotFit(f"original image {pattern} not found")
        for f in hits:
            found.add((kind, f.name.split(".")[0]))
            f.unlink()
    return sorted(found)


def replace_files(patterns, src, app, png="icon.png"):
    """Swaps pictures that are not Android resources (Flutter and Compose files) in place."""
    icons = ROOT / "look/icons" / app
    for pattern in patterns:
        hits = list(src.glob(pattern))
        if not hits:
            raise DoesNotFit(f"original picture {pattern} not found")
        for f in hits:
            shutil.copy(icons / ("foreground.xml" if f.suffix == ".xml" else png), f)


def palette(cfg, src, res):
    """Family colours for apps that keep their colours in files with Material role names."""
    if not cfg.get("palette"):
        return
    roles = json.loads((ROOT / "look/colors.json").read_text())
    for item in cfg["palette"]:
        tone, pattern = roles[item["tone"]], item["name"]
        path = src / item["file"]
        if not path.exists():
            raise DoesNotFit(f"{item['file']} is gone")
        text, used, out = path.read_text(), 0, []
        for role, value in tone.items():
            name = pattern.replace("{Role}", role[0].upper() + role[1:]).replace("{}", role)
            if path.suffix == ".kt":
                text, n = re.subn(rf"(val {name} = Color\((?:color = )?)0x[0-9A-Fa-f]{{8}}", rf"\g<1>0xFF{value[1:]}", text)
            else:
                n = text.count(f'name="{name}"')
                if n: out.append((name, value))
            used += n
        if used < 5:
            raise DoesNotFit(f"{item['file']}: the colour names changed")
        if path.suffix == ".kt":
            path.write_text(text)
        else:
            folder = res / path.parent.name
            folder.mkdir(parents=True, exist_ok=True)
            (folder / f"next_palette_{item['tone']}.xml").write_text(
                "<resources>\n" + "".join(f'  <color name="{k}">{v}</color>\n' for k, v in out) + "</resources>\n")


def rename(cfg, src, label):
    """Replaces the original name in the texts on screen, in every language.
    Texts about the licence, the makers and file formats keep it. Looks only, so it never stops an update."""
    rule = cfg.get("rename")
    if not rule:
        return
    word, keep = re.compile(rule["word"]), re.compile("|".join(["licen[cs]e", "url"] + rule.get("keep", [])), re.I)
    count = 0

    def one(m):
        nonlocal count
        if keep.search(m[2]) or "//" in m[3] or "\u00a9" in m[3]:
            return m[0]
        text, n = word.subn(label.replace("'", ""), m[3])
        count += n
        return m[1] + text + m[4]

    if rule.get("json"):
        files, element = src.glob(rule["json"]), re.compile(r'(\"([A-Za-z0-9_@]+)\":\s*")((?:[^"\\\n]|\\.)*)(")')
    else:
        files = (f for f in list(src.glob("**/res/values*/*.xml")) + list(src.glob("**/composeResources/values*/*.xml")) if "/build/" not in str(f))
        element = re.compile(r'(<string name="([^"]+)"[^>]*>)(.*?)(</string>)', re.S)
    for f in files:
        old = f.read_text(encoding="utf-8")
        new = element.sub(one, old)
        if new != old:
            f.write_text(new, encoding="utf-8")
    print(f"original name replaced in {count} texts")


def overlay(cfg, dest, channel, images, src):
    app, res = cfg["id"], dest / "res"
    icons = ROOT / "look" / "icons" / app
    label = cfg["name"] + (" TEST" if channel == "test" else "")
    for d in ("drawable", "values", "values-ar", "mipmap-anydpi-v26", "raw"):
        (res / d).mkdir(parents=True, exist_ok=True)
    shutil.copy(icons / "foreground.xml", res / "drawable/next_icon_foreground.xml")
    shutil.copy(icons / "monochrome.xml", res / "drawable/next_icon_monochrome.xml")
    shutil.copy(ROOT / "look/ic_background.xml", res / "drawable/next_icon_background.xml")
    adaptive = (f'<adaptive-icon {ANDROID}><background android:drawable="@drawable/next_icon_background"/>'
                '<foreground android:drawable="@drawable/next_icon_foreground"/>'
                '<monochrome android:drawable="@drawable/next_icon_monochrome"/></adaptive-icon>\n')
    ours, home = res, src / cfg["imagesInto"] if cfg.get("imagesInto") else res
    for kind, base in [("mipmap", "next_icon")] + images:
        # some projects keep their pictures in a library that other parts read
        res = ours if base == "next_icon" else home
        (res / "mipmap-anydpi-v26").mkdir(exist_ok=True)
        (res / kind).mkdir(exist_ok=True)
        if "background" in base:
            shutil.copy(ROOT / "look/ic_background.xml", res / kind / f"{base}.xml")
        elif "foreground" in base:
            shutil.copy(icons / "foreground.xml", res / kind / f"{base}.xml")
        elif re.search("monochrome|notification|quicksettings|splash", base):
            shutil.copy(icons / "monochrome.xml", res / kind / f"{base}.xml")
        elif kind == "mipmap":
            (res / "mipmap-anydpi-v26" / f"{base}.xml").write_text(adaptive)
            (res / "mipmap-xxxhdpi").mkdir(exist_ok=True)
            shutil.copy(icons / "icon.png", res / "mipmap-xxxhdpi" / f"{base}.png")
        else:
            (res / f"{kind}-nodpi").mkdir(exist_ok=True)
            shutil.copy(icons / "icon.png", res / f"{kind}-nodpi" / f"{base}.png")

    res = ours
    up = cfg.get("upstream")
    if up:
        en = (f"{label} is made from {up['name']} {up['version']} by {up['author']}.\\n\\nLicence: {cfg['licence']}. "
              f"The name, icon and colours are changed, and trackers are removed. It is not an official version, "
              f"so please do not send its problems to the original makers.\\n\\nBuilt from commit {up['commit'][:12]}.")
        ar = (f"{label} معمول من {up['name']} {up['version']} من {up['author']}.\\n\\nالرخصة: {cfg['licence']}. "
              f"الاسم والأيقونة والألوان متغيرة، والمتتبعات متشالة. دي مش نسخة رسمية، فمتبعتش مشاكلها لأصحاب التطبيق الأصلي."
              f"\\n\\nمبني من commit {up['commit'][:12]}.")
    else:
        en = f"{label}: {cfg['summary']}\\n\\nLicence: {cfg['licence']}. {cfg.get('credit', '')}"
        ar = f"{label}\\n\\nالرخصة: {cfg['licence']}. {cfg.get('credit', '')}"

    def strings(pairs):
        body = "".join(
                       f'  <string name="{k}">{escape(v).replace(chr(39), chr(92) + chr(39))}</string>\n' for k, v in pairs)
        return f"<resources>\n{body}</resources>\n"

    (res / "values/next_strings.xml").write_text(strings([
        ("next_about_name", label), ("next_about_title", "About"), ("next_about_body", en),
        ("next_about_original_url", f"https://github.com/{up['repo']}" if up else ""),
        ("next_about_source_url", SOURCE_URL),
        ("next_about_open_original", "Open the original project"), ("next_about_open_source", "Source code of this version"),
    ] + [(k, label if v == "$label" else v) for k, v in cfg.get("strings", {}).items()]))
    (res / "values-ar/next_strings.xml").write_text(strings([
        ("next_about_title", "عن التطبيق"), ("next_about_body", ar),
        ("next_about_open_original", "افتح المشروع الأصلي"), ("next_about_open_source", "كود النسخة دي")]))
    for name in cfg.get("stringsEverywhere", []):
        for f in src.glob("**/res/values-*/*.xml"):
            if f'name="{name}"' in f.read_text(errors="replace") and "/build/" not in str(f):
                (res / f.parent.name).mkdir(exist_ok=True)
                (res / f.parent.name / f"next_{name}.xml").write_text(strings([(name, label)]))
    for folder, colours in cfg.get("colors", {}).items():
        (res / folder).mkdir(exist_ok=True)
        (res / folder / "next_colors.xml").write_text(
            "<resources>\n" + "".join(f'  <color name="{k}">{v}</color>\n' for k, v in colours.items()) + "</resources>\n")
    (res / "raw/next_keep.xml").write_text(
        '<resources xmlns:tools="http://schemas.android.com/tools" tools:keep="@string/next_about_*"/>\n')
    shutil.copytree(ROOT / "look/about/java", dest / "java")

    drop = "".join(f'  <uses-permission android:name="{p}" tools:node="remove"/>\n' for p in cfg.get("dropPermissions", []))
    relabel = cfg.get("relabel", {})
    attrs = "".join(f' {k}="{label if v == "$label" else v}"' for k, v in relabel.items())
    replace = f' tools:replace="{",".join(relabel)}"' if relabel else ""
    (dest / "AndroidManifest.xml").write_text(
        f'<manifest {ANDROID} xmlns:tools="http://schemas.android.com/tools">\n{drop}'
        f'  <application{attrs}{replace}>\n'
        '    <activity android:name="nextapps.about.AboutActivity" android:exported="true" '
        'android:label="@string/next_about_title" android:theme="@android:style/Theme.DeviceDefault.DayNight">\n'
        '      <intent-filter><action android:name="android.intent.action.APPLICATION_PREFERENCES"/>'
        '<category android:name="android.intent.category.DEFAULT"/></intent-filter>\n'
        '    </activity>\n  </application>\n</manifest>\n')


def main():
    a = argparse.ArgumentParser()
    a.add_argument("app"); a.add_argument("--channel", choices=["test", "release"], required=True)
    a.add_argument("--out", required=True); a.add_argument("--tag"); a.add_argument("--commit")
    a = a.parse_args()
    cfg, out = load(a.app), pathlib.Path(a.out).resolve()
    test = a.channel == "test"
    cfg = json.loads(json.dumps(cfg).replace("$package", cfg["package"] + (".test" if test else ""))
                     .replace("$flutterPlatforms", "android-arm64,android-x64" if test else "android-arm64")
                     .replace("$x64", "-Px64" if test else ""))
    label, images = cfg["name"] + (" TEST" if a.channel == "test" else ""), []
    up = cfg.get("upstream")
    if up and a.commit:
        up.update(tag=a.tag, commit=a.commit, version=version_of(up, a.tag))
    out.mkdir(parents=True)
    if up:
        src = out / "src"
        fetch(up, src)
        try:
            apply_edits(fill(cfg.get("edits", []), label, a.channel), src)
            replace_files(cfg.get("pictures", []), src, cfg["id"])
            replace_files(cfg.get("symbols", []), src, cfg["id"], "symbol.png")
            images = replace_images(cfg.get("images", []), src, cfg["id"])
            rename(cfg, src, label)
            palette(cfg, src, out / "overlay/res")
        except DoesNotFit as e:
            print(f"DOES NOT FIT: {cfg['name']} {up['version']}: {e}", file=sys.stderr)
            (out / "does-not-fit.txt").write_text(str(e))
            raise SystemExit(3)
    else:
        src = ROOT / "own"
    overlay(cfg, out / "overlay", a.channel, images, src)
    config = {
        "module": cfg["module"], "package": cfg["package"] + (".test" if a.channel == "test" else ""),
        "codeStep": cfg.get("codeStep", 10), "revision": cfg.get("revision", 0),
        "abis": ["arm64-v8a"] + (["x86_64"] if a.channel == "test" else []),
        "placeholders": {k: v.replace("$label", label) for k, v in cfg.get("placeholders", {}).items()},
        "classpath": cfg["classpath"], "overlay": str(out / "overlay"),
    }
    (out / "config.json").write_text(json.dumps(config, indent=1))
    (out / "app.json").write_text(json.dumps(cfg, indent=1))
    (out / "src-path").write_text(str(src / cfg.get("dir", ".")))
    print(f"ready: {cfg['name']} {up['version'] if up else ''}")


def version_of(up, tag):
    m = re.fullmatch(up["tagPattern"], tag)
    if not m:
        raise SystemExit(f"tag {tag!r} does not look like a release of {up['repo']}")
    return m.group(1)


if __name__ == "__main__":
    main()
