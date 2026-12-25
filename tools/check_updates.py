#!/usr/bin/env python3
"""Looks for new versions of the originals and for apps that were never released.

Prints one line of JSON: a list of {app, tag, commit}. Apps that need a person get an issue instead.
"""
import io, json, os, pathlib, re, subprocess, sys, time, urllib.request, zipfile
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import tell
ROOT = pathlib.Path(__file__).resolve().parent.parent
WAIT_DAYS = 2  # a stolen project is usually noticed in the first days


def number(version):
    return tuple(int(x) for x in re.findall(r"\d+", version))


def releases(up):
    """All release tags, newest first, with the full id of the commit each one points at."""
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
    return sorted(found, reverse=True)


def first_seen():
    """When this job saw each version first. The dates inside a project are written by whoever made the commit, so they prove nothing.

    The list lives in the file that the last run of this same job kept. Without it the waiting only starts again."""
    if not tell.REPO:
        return {}
    for a in tell.gh(f"repos/{tell.REPO}/actions/artifacts?name=seen&per_page=30")["artifacts"]:
        run = tell.gh(f"repos/{tell.REPO}/actions/runs/{a['workflow_run']['id']}")
        if not a["expired"] and run["path"].split("@")[0] == ".github/workflows/check.yml" and run["head_branch"] == "main":
            data = subprocess.run(["gh", "api", f"repos/{tell.REPO}/actions/artifacts/{a['id']}/zip"], capture_output=True, check=True).stdout
            return json.loads(zipfile.ZipFile(io.BytesIO(data)).read("seen.json"))
    return {}


def ripe(app, up, found, seen, now):
    """The newest version above ours that has been in the open long enough, and marks the others as seen."""
    best = None
    for version, tag, commit in found:
        if version > number(up["version"]):
            since = seen.setdefault(f"{app} {tag} {commit}", now)
            # a little less than two days, because the daily job never starts at the same minute
            if best is None and now - since >= WAIT_DAYS * 86400 - 7200:
                best = tag, commit
    return best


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
    try: seen = first_seen()
    except Exception as e:
        seen = {}; print(f"the list of seen versions could not be read, so the waiting starts again: {e}", file=sys.stderr)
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
                found = releases(up)
                version, tag, commit = found[0]
                if version > number(up["version"]):
                    # the owner asked for this app by name: no waiting
                    ready = (tag, commit) if only else ripe(cfg["id"], up, found, seen, time.time())
                    ripe(cfg["id"], up, found, seen, time.time())
                    if ready:
                        want.update(tag=ready[0], commit=ready[1])
                    else:
                        print(f"{cfg['name']}: {tag} is too fresh, waiting", file=sys.stderr)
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
    pathlib.Path("seen.json").write_text(json.dumps(seen))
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
