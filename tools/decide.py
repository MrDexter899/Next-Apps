#!/usr/bin/env python3
"""Decides what happens to a built update: go, hold (wait for the owner's press) or stop.

  decide.py <app> --work <dir with the release APK> --test success|failure [--tag T --commit C]
Reads the APK again here, because the report from the build job was made next to other people's code.
"""
import argparse, hashlib, json, os, pathlib, re, subprocess, sys
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import check_updates, prepare, report, tell
ROOT = pathlib.Path(__file__).resolve().parent.parent
WORDS = {"new permission": "صلاحية جديدة", "new special access": "صلاحية خاصة جديدة", "new address": "عنوان جديد في الكود"}


def judge(cfg, rep, accepted, released, test):
    """Returns (verdict, reasons in Arabic)."""
    broken, new = report.compare(cfg, rep, accepted)
    stop = [f"قاعدة ممنوع كسرها: {b}" for b in broken]
    if rep["package"] != cfg["package"]:
        stop.append(f"اسم الحزمة {rep['package']} مش {cfg['package']}")
    if rep["versionCode"] <= released.get("versionCode", 0):
        stop.append(f"رقم النسخة مش أعلى من الحالية ({rep['versionCode']})")
    if set(rep["abis"]) - {"arm64-v8a"}:
        stop.append("فيه أجزاء لمعالج غير معالج موبايلك")
    if test != "success":
        stop.append("الاختبار على المحاكي منجحش")
    if stop:
        return "stop", stop
    hold = [f"{WORDS[n.split(': ')[0]]}: {n.split(': ', 1)[1]}" for n in new]
    if cfg.get("hold") == "always":
        hold.insert(0, "التطبيق ده حساس، فكل تحديث ليه بيستنى موافقتك")
    return ("hold" if hold else "go"), hold


def changes(up, commit):
    """What the makers wrote about their changes. It is their text, so it only goes inside a code block."""
    if not up or up["commit"] == commit:
        return "أول نسخة، أو تغيير عندنا احنا بس."
    link = f"https://github.com/{up['repo']}/compare/{up['commit']}...{commit}"
    try:
        d = check_updates.api(f"repos/{up['repo']}/compare/{up['commit']}...{commit}")
        titles = [re.sub(r"[`@<>]", "", c["commit"]["message"].splitlines()[0])[:110] for c in d["commits"]]
        return f"{d['total_commits']} تغيير. [شوفهم كلهم]({link})\n\n```\n" + "\n".join(titles[-40:]) + "\n```"
    except Exception:
        return f"[شوف التغييرات]({link})"


def protected():
    """The approval step must really wait for a person. Without the setting GitHub lets it pass by itself."""
    try:
        rules = tell.gh(f"repos/{tell.REPO}/environments/approval")["protection_rules"]
        return any(r["type"] == "required_reviewers" and r.get("reviewers") for r in rules)
    except Exception:
        return False


def main():
    a = argparse.ArgumentParser()
    a.add_argument("app"); a.add_argument("--work", required=True); a.add_argument("--test", required=True)
    a.add_argument("--tag", default=""); a.add_argument("--commit", default="")
    a = a.parse_args()
    cfg, work, folder = prepare.load(a.app), pathlib.Path(a.work), ROOT / "apps" / a.app
    read = lambda n: json.loads((folder / n).read_text()) if (folder / n).exists() else {}
    released, up = read("released.json"), cfg.get("upstream")
    tag, commit = a.tag or (up or {}).get("tag", "own"), a.commit or (up or {}).get("commit", "")
    key = f"{tag}-{check_updates.change(folder, cfg)}"
    apk, misfit = work / "app-unsigned.apk", work / "does-not-fit.txt"
    sha = ""
    if misfit.exists():
        verdict, why = "stop", ["تغييراتنا (الشكل والاسم) مبقتش راكبة على النسخة الجديدة: `" + re.sub(r"[`\n]", " ", misfit.read_text())[:300] + "`"]
    elif not apk.exists():
        verdict, why = "stop", ["النسخة الجديدة متبنتش"]
    else:
        rep = report.make(apk, None)
        sha = hashlib.sha256(apk.read_bytes()).hexdigest()
        verdict, why = judge(cfg, rep, read("accepted.json"), released, a.test)
        (work / "checked.json").write_text(json.dumps({"versionName": rep["versionName"], "versionCode": rep["versionCode"], "unsigned": sha, "change": check_updates.change(folder, cfg),
                                                       "accepted": {k: rep[k] for k in ("permissions", "services", "hosts")}}))
        print(report.markdown(cfg, rep, *report.compare(cfg, rep, read("accepted.json"))))
    run = f"https://github.com/{tell.REPO}/actions/runs/{os.environ.get('GITHUB_RUN_ID', '')}"
    if verdict == "hold" and tell.REPO and not protected():
        verdict = "setup"  # not kept against this version: it is tried again after the setting is there
        why = ["خطوة الموافقة مش متظبطة على GitHub (environment اسمه approval ومعاه اسمك)، فمش هكمل من غيرها"]
        tell.problem(cfg, "setup", "\n".join(why), kind="setup")
    lines = "\n".join(f"- {w}" for w in why)
    if verdict == "stop":
        tell.problem(cfg, key, f"تحديث {tag} وقف. النسخة القديمة عندك شغالة زي ما هي.\n\nالسبب:\n{lines}\n\n[تفاصيل]({run})")
    elif verdict == "hold":
        tell.problem(cfg, key, f"تحديث {tag} جاهز ومستني ضغطة منك.\n\nليه مستني:\n{lines}\n\nاللي اتغير: {changes(up, commit)}\n\n"
                     f"لو موافق: افتح [الصفحة دي]({run})، اضغط **Review deployments**، علّم على **approval**، واضغط **Approve and deploy**. "
                     "لو مش مطمن اضغط **Reject**، والقديمة هتفضل زي ما هي.", title="تحديث مستني موافقتك", kind="hold")
    print(f"{cfg['name']} {tag}: {verdict}\n{lines}")
    if "GITHUB_OUTPUT" in os.environ:
        with open(os.environ["GITHUB_OUTPUT"], "a") as f:
            checked = hashlib.sha256((work / "checked.json").read_bytes()).hexdigest() if sha else ""
            f.write(f"verdict={verdict}\nsha={sha}\nchecked={checked}\nkey={cfg.get('key', 'family')}\n")


if __name__ == "__main__":
    main()
