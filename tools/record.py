#!/usr/bin/env python3
"""record.py <app> <checked.json> <signed.apk or -> [--tag T --commit C --owner N]: writes down what was released."""
import argparse, hashlib, json, pathlib, sys
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import check_updates, prepare
ROOT = pathlib.Path(__file__).resolve().parent.parent


def main():
    a = argparse.ArgumentParser()
    a.add_argument("app"); a.add_argument("checked"); a.add_argument("signed"); a.add_argument("--waiting", default="", help="a file that the owner's PC still has to sign")
    a.add_argument("--tag", default=""); a.add_argument("--commit", default="")
    a = a.parse_args()
    folder, cfg = ROOT / "apps" / a.app, prepare.load(a.app)
    checked = json.loads(pathlib.Path(a.checked).read_text())
    up, file = cfg.get("upstream"), folder / "released.json"
    old = json.loads(file.read_text()) if file.exists() else {}
    if up and a.commit:
        up.update(version=prepare.version_of(up, a.tag), tag=a.tag, commit=a.commit)
        (folder / "app.json").write_text(json.dumps(cfg, indent=1, ensure_ascii=False) + "\n")
    signed = hashlib.sha256(pathlib.Path(a.signed).read_bytes()).hexdigest() if a.signed != "-" else ""
    entry = {"tag": f"{a.app}-{checked['versionCode']}", "versionCode": checked["versionCode"], "unsigned": checked["unsigned"], "signed": signed}
    if a.waiting:
        entry["waiting"] = hashlib.sha256(pathlib.Path(a.waiting).read_bytes()).hexdigest()
    new = {"version": checked["versionName"], "versionCode": checked["versionCode"], "commit": (up or {}).get("commit"),
           "ownerId": old.get("ownerId") or (check_updates.api("repos/" + up["repo"])["owner"]["id"] if up else None),
           "change": checked["change"], "files": [entry] + [f for f in old.get("files", []) if f["tag"] != entry["tag"]][:1]}
    file.write_text(json.dumps(new, indent=1) + "\n")
    (folder / "accepted.json").write_text(json.dumps(checked["accepted"], indent=1) + "\n")


if __name__ == "__main__":
    main()
