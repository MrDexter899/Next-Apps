#!/usr/bin/env python3
"""Decides which apps a push has to build: the ones it touched, or a list the message names, like [build: tube,maps]."""
import json, os, pathlib, re, subprocess
ROOT = pathlib.Path(__file__).resolve().parent.parent
known = sorted(p.parent.name for p in (ROOT / "apps").glob("*/app.json"))
asked = os.environ.get("ASKED", "")
m = re.search(r"\[build: ?([a-z, ]+)\]", os.environ.get("MESSAGE", ""))
if m: asked = m[1]
if asked:
    names = known if asked.strip() == "all" else [n for n in re.split(r"[ ,]+", asked.strip()) if n in known]
else:
    files = subprocess.run(["git", "diff", "--name-only", "HEAD~1"], capture_output=True, text=True, cwd=ROOT).stdout.split()
    names = {f.split("/")[1] for f in files if f.startswith(("apps/", "own/")) and f.count("/") > 1}
    if any(f.startswith(("tools/", "look/", ".github/workflows/build")) for f in files): names.add("rotation")
    names = [n for n in known if n in names]
rows = [{"app": n, "java": json.loads((ROOT / "apps" / n / "app.json").read_text()).get("java", "21")} for n in names]
out = f"matrix={json.dumps(rows)}\nany={'true' if rows else 'false'}\n"
print(out)
if "GITHUB_OUTPUT" in os.environ: open(os.environ["GITHUB_OUTPUT"], "a").write(out)
