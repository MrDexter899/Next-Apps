#!/usr/bin/env python3
"""Looks for new versions of the originals and for apps that were never released.

Prints one line of JSON: a list of {app, tag, commit}. Apps that need a person get an issue instead.
"""
import json, os, pathlib, re, subprocess, sys, time, urllib.request
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import tell
ROOT = pathlib.Path(__file__).resolve().parent.parent
WAIT_DAYS = 2  # a stolen project is usually noticed in the first days


def number(version):
    return tuple(int(x) for x in re.findall(r"\d+", version))


def newest(up):
    """The newest release tag, with the full id of the commit it points at."""
    out = subprocess.check_output(["git", "ls-remote", "--tags", f"https://github.com/{up['repo']}.git"], text=True, timeout=120)
    tags = {}
    for line in out.splitlines():
        commit, ref = line.split("\t")
        name = ref.removeprefix("refs/tags/")
        if name.endswith("^{}"):  # the commit behind a signed tag
            tags[name[:-3]] = commit
        else:
            tags.setdefault(name, commit)
    found = [(number(m[1]), t, c) for t, c in tags.items() if (m := re.fullmatch(up["tagPattern"], t))]
    if not found:
        raise RuntimeError("no release tag found")
    return max(found)


def api(path):
    r = urllib.request.Request("https://api.github.com/" + path, headers={"Accept": "application/vnd.github+json"})
    if os.environ.get("GH_TOKEN"):
        r.add_header("Authorization", "Bearer " + os.environ["GH_TOKEN"])
    return json.load(urllib.request.urlopen(r, timeout=60))


def owner_problem(up, known, info):
    """In plain Arabic: what changed about who owns the original, or None."""
    if info["full_name"].lower() != up["repo"].lower():
        return f"المشروع الأصلي اتنقل من {up['repo']} إلى {info['full_name']}"
    if known and info["owner"]["id"] != known:
        return f"صاحب المشروع الأصلي {up['repo']} اتغير (نفس الاسم، حساب تاني)"
    if info.get("archived"):
        return f"أصحاب {up['repo']} قفلوا المشروع، ومفيش تحديثات تانية هتيجي منه"


def main():
    only, todo = os.environ.get("ONLY", "").strip(), []
    for file in sorted((ROOT / "apps").glob("*/app.json")):
        cfg = json.loads(file.read_text())
        if only and cfg["id"] != only:
            continue
        released = json.loads(p.read_text()) if (p := file.with_name("released.json")).exists() else {}
        want = {"app": cfg["id"], "tag": "", "commit": ""}
        up = cfg.get("upstream")
        try:
            if up:
                info = api("repos/" + up["repo"])
                problem = owner_problem(up, released.get("ownerId"), info)
                if problem:
                    tell.problem(cfg, "owner", problem + ". وقفت تحديثاته لحد ما تقرر. النسخة اللي عندك شغالة زي ما هي.")
                    continue
                version, tag, commit = newest(up)
                if version > number(up["version"]):
                    age = time.time() - time.mktime(time.strptime(api(f"repos/{up['repo']}/commits/{commit}")["commit"]["committer"]["date"], "%Y-%m-%dT%H:%M:%SZ"))
                    if age < WAIT_DAYS * 86400 and not only:
                        print(f"{cfg['name']}: {tag} is too fresh, waiting", file=sys.stderr)
                    else:
                        want.update(tag=tag, commit=commit)
                elif commit != up["commit"] and tag == up["tag"]:
                    tell.problem(cfg, "moved-" + commit[:12], f"نفس رقم النسخة {tag} بقى بيشاور على كود تاني في المشروع الأصلي. ده مش طبيعي، فمخدتوش.")
                    continue
        except Exception as e:
            print(f"{cfg['name']}: could not look: {e}", file=sys.stderr)
            continue
        if not want["tag"] and released.get("commit") == (up or {}).get("commit") and released.get("change") == change(file.parent, cfg):
            continue
        key = (want["tag"] or (up or {}).get("tag") or "own") + "-" + change(file.parent, cfg)
        if tell.already(cfg, key) and not only:
            print(f"{cfg['name']}: {key} is already waiting for the owner", file=sys.stderr)
            continue
        todo.append(want)
    print(json.dumps(todo))


def change(folder, cfg):
    """A short mark for our own side of an app, so that it is released again when we change something."""
    import hashlib
    h = hashlib.sha256()
    if cfg.get("own"):
        for f in sorted((ROOT / "own" / cfg["id"] / "src/main").rglob("*")) + sorted((ROOT / "own/shared/src").rglob("*")) + [ROOT / "own" / cfg["id"] / "build.gradle.kts"]:
            if f.is_file(): h.update(f.read_bytes())
    clean = {k: v for k, v in cfg.items() if k != "upstream"}
    h.update(json.dumps(clean, sort_keys=True).encode())
    return h.hexdigest()[:10]


if __name__ == "__main__":
    main()
