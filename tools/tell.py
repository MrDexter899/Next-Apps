#!/usr/bin/env python3
"""Tells the owner something in plain Arabic, as an issue on GitHub (which also sends an email).

  tell.py close <app>     closes what was open for this app
  tell.py sign <app>      asks for the signature that only the owner's PC can give
"""
import calendar, json, os, pathlib, subprocess, sys, time
ROOT = pathlib.Path(__file__).resolve().parent.parent
REPO = os.environ.get("GITHUB_REPOSITORY", "")


def gh(*args, body=None):
    return json.loads(subprocess.run(["gh", "api", *args] + (["--input", "-"] if body else []), input=json.dumps(body) if body else None,
                                     capture_output=True, text=True, check=True).stdout or "null")


def issues(cfg):
    """Only issues that this machine wrote: anybody may open one on a public repo."""
    if not REPO: return []
    return [i for i in gh(f"repos/{REPO}/issues?state=open&labels=app-{cfg['id']}&per_page=100&creator=github-actions[bot]")
            if i["user"]["login"] == "github-actions[bot]"]


# How many days an issue speaks for its version. A stop may be bad luck (a slow emulator), so it is tried again after a week.
# GitHub itself drops an unanswered approval after 30 days.
DAYS = {"stop": 7, "hold": 29, "setup": 7}


def fresh(issue, kind, key):
    age = time.time() - calendar.timegm(time.strptime(issue["created_at"], "%Y-%m-%dT%H:%M:%SZ"))
    return f"<!-- {kind} {key} -->" in (issue["body"] or "") and age < DAYS.get(kind, 3650) * 86400


def already(cfg, key):
    return any(fresh(i, kind, key) for i in issues(cfg) for kind in ("stop", "hold"))


def close(cfg):
    for i in issues(cfg):
        gh(f"repos/{REPO}/issues/{i['number']}", "-X", "PATCH", body={"state": "closed"})


def problem(cfg, key, text, title="وقف ومحتاجك", kind="stop"):
    """One open issue for each app: the newest word replaces the older ones."""
    body = f"{text}\n\n<!-- {kind} {key} -->"
    print(f"[{cfg['name']}] {title}: {text}", file=sys.stderr)
    # an approval always gets a new issue, because the link in it belongs to one run
    if REPO and (kind == "hold" or not any(fresh(i, kind, key) for i in issues(cfg))):
        close(cfg)
        gh(f"repos/{REPO}/issues", "-X", "POST", body={"title": f"{cfg['name']}: {title}", "body": body, "labels": [f"app-{cfg['id']}"]})


if __name__ == "__main__":
    cfg = json.loads((ROOT / "apps" / sys.argv[2] / "app.json").read_text())
    if sys.argv[1] == "close":
        close(cfg)
    if sys.argv[1] == "sign":
        r = json.loads((ROOT / "apps" / sys.argv[2] / "released.json").read_text())
        problem(cfg, "sign-" + r["files"][0]["tag"], f"""انت وافقت على {cfg['name']} {r['version']}. فاضل توقيعك، والمفتاح على جهازك انت بس.

1. شغّل على الكمبيوتر: `.\\sign.ps1 {cfg['id']} {r['versionCode']} {r['files'][0]['waiting'][:16]}`
2. السكريبت هينزّل الملف، ويتأكد إنه نفس الملف اللي وافقت عليه وإن مفيهوش صلاحية نت، وبعدها يطلب باسورد المفتاح.
3. هيفتحلك صفحة النسخة: اضغط القلم، واسحب الملف `{cfg['id']}.apk` فيها، واحفظ.
4. افتح Actions ← Renew the store's source ← Run workflow.""", title="مستني توقيعك", kind="sign")
