"""Tests of the machine itself: what it lets through, and what it stops. Run: python3 tests/test_machine.py"""
import json, os, pathlib, sys, tempfile, unittest, zipfile
ROOT = pathlib.Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "tools"))
import check_updates, decide, prepare, report, same_content_check as same, tell

CFG = {"id": "x", "name": "Next X", "package": "nextapps.x"}
GOOD = {"package": "nextapps.x", "versionCode": 20, "versionName": "2", "abis": ["arm64-v8a"], "permissions": ["android.permission.INTERNET"],
        "services": [], "hosts": ["example.org"], "trackers": [], "debuggable": False, "authorities": ["nextapps.x.files"]}
KNOWN = {"permissions": GOOD["permissions"], "services": [], "hosts": GOOD["hosts"]}


def judge(cfg=None, test="success", released=None, **change):
    return decide.judge(CFG | (cfg or {}), GOOD | change, KNOWN, released or {"versionCode": 10}, test)


class Judge(unittest.TestCase):
    def test_a_quiet_update_goes(self): self.assertEqual(judge()[0], "go")
    def test_new_permission_waits(self): self.assertEqual(judge(permissions=KNOWN["permissions"] + ["android.permission.CAMERA"])[0], "hold")
    def test_new_address_waits(self): self.assertEqual(judge(hosts=["example.org", "new.example"])[0], "hold")
    def test_new_service_waits(self): self.assertEqual(judge(services=["android.permission.BIND_ACCESSIBILITY_SERVICE"])[0], "hold")
    def test_tracker_stops(self): self.assertEqual(judge(trackers=["Sentry"])[0], "stop")
    def test_failed_test_stops(self): self.assertEqual(judge(test="failure")[0], "stop")
    def test_older_version_stops(self): self.assertEqual(judge(released={"versionCode": 20})[0], "stop")
    def test_wrong_package_stops(self): self.assertEqual(judge(package="nextapps.vault")[0], "stop")
    def test_debuggable_stops(self): self.assertEqual(judge(debuggable=True)[0], "stop")
    def test_shared_id_with_original_stops(self): self.assertEqual(judge(authorities=["org.original.files"])[0], "stop")
    def test_internet_in_vault_stops_even_if_known(self): self.assertEqual(judge(cfg={"noInternet": True, "hold": "always"})[0], "stop")

    def test_special_apps_always_wait(self):
        for app in ("vault", "auth", "keyboard"):
            self.assertEqual(json.loads((ROOT / f"apps/{app}/app.json").read_text())["hold"], "always", app)
        self.assertEqual(judge(cfg={"hold": "always"})[0], "hold")

    def test_vault_and_auth_have_their_own_key_and_no_internet(self):
        for app in ("vault", "auth"):
            cfg = json.loads((ROOT / f"apps/{app}/app.json").read_text())
            self.assertTrue(cfg["noInternet"]); self.assertEqual(cfg["key"], "vault")

    def test_without_github_there_is_no_approval(self): self.assertFalse(decide.protected())


def tree(*lines):
    return "E: manifest (line=1)\n" + "\n".join(lines)


A = "    A: http://schemas.android.com/apk/res/android:"


class Manifest(unittest.TestCase):
    """The lines are what aapt2 really prints for made-up apps."""
    def test_plain(self):
        got = report.manifest(tree("  E: uses-permission (line=2)", A + 'name(0x01010003)="android.permission.CAMERA" (Raw: "android.permission.CAMERA")',
                                   "  E: application (line=3)", A + "debuggable(0x0101000f)=false", "  E: service (line=4)",
                                   A + 'permission(0x01010006)="android.permission.BIND_ACCESSIBILITY_SERVICE" (Raw: "x")',
                                   A + 'authorities(0x01010018)="a.b;c.d" (Raw: "a.b;c.d")'))
        self.assertEqual(got, (["android.permission.CAMERA"], ["android.permission.BIND_ACCESSIBILITY_SERVICE"], ["a.b", "c.d"], False, []))

    def test_hidden_permission_stops(self):  # Android reads this tag, the usual summary does not show it
        perms, _, _, _, odd = report.manifest(tree("  E: uses-permission-sdk-m (line=1)", A + 'name(0x01010003)="android.permission.INTERNET" (Raw: "x")'))
        self.assertIn("android.permission.INTERNET", perms); self.assertTrue(odd)
        self.assertEqual(judge(odd=odd)[0], "stop")

    def test_asking_to_see_an_app_is_not_taking_its_id(self):
        auth = 'authorities(0x01010018)="car.app" (Raw: "car.app")'
        self.assertEqual(report.manifest(tree("  E: queries (line=1)", "    E: provider (line=2)", "  " + A + auth))[2], [])
        self.assertEqual(report.manifest(tree("  E: queries (line=1)", "    E: package (line=2)", "  E: application (line=3)", "    E: provider (line=4)", "  " + A + auth))[2], ["car.app"])

    def test_references_do_not_hide_anything(self):
        self.assertTrue(report.manifest(tree("  E: application (line=1)", A + "debuggable(0x0101000f)=@0x7f010000"))[3])
        self.assertTrue(report.manifest(tree("  E: service (line=1)", A + "permission(0x01010006)=@0x7f020000"))[4])
        self.assertTrue(report.manifest(tree("  E: uses-permission (line=1)", A + "name(0x01010003)=@0x7f020000"))[4])
        self.assertTrue(report.manifest(tree("  E: application (line=1)", A + "(0x0101000f)=true"))[3])


class Waiting(unittest.TestCase):
    UP = {"version": "1.0"}
    FOUND = [((1, 2), "1.2", "c" * 40), ((1, 1), "1.1", "b" * 40), ((1, 0), "1.0", "a" * 40)]
    DAY = 86400

    def test_a_new_version_waits_two_days_from_when_we_saw_it(self):
        seen = {}
        self.assertIsNone(check_updates.ripe("x", self.UP, self.FOUND, seen, 0))
        self.assertIsNone(check_updates.ripe("x", self.UP, self.FOUND, seen, self.DAY))
        self.assertEqual(check_updates.ripe("x", self.UP, self.FOUND, seen, 2 * self.DAY - 60), ("1.2", "c" * 40))

    def test_a_newer_one_does_not_hold_back_the_older_one(self):
        seen = {f"x 1.1 {'b' * 40}": 0}
        self.assertEqual(check_updates.ripe("x", self.UP, self.FOUND, seen, 2 * self.DAY), ("1.1", "b" * 40))

    def test_a_moved_tag_starts_again(self):
        seen = {f"x 1.2 {'d' * 40}": 0}
        self.assertIsNone(check_updates.ripe("x", self.UP, self.FOUND[:1], seen, 9 * self.DAY))


class Issues(unittest.TestCase):
    def issue(self, mark, days):
        import time
        return {"body": f"x <!-- {mark} -->", "created_at": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime(time.time() - days * 86400))}

    def test_how_long_an_answer_counts(self):
        self.assertTrue(tell.fresh(self.issue("stop v1", 1), "stop", "v1"))
        self.assertFalse(tell.fresh(self.issue("stop v1", 8), "stop", "v1"))   # bad luck is tried again
        self.assertTrue(tell.fresh(self.issue("hold v1", 20), "hold", "v1"))
        self.assertFalse(tell.fresh(self.issue("hold v1", 31), "hold", "v1"))  # GitHub dropped it by now
        self.assertFalse(tell.fresh(self.issue("stop v1", 1), "hold", "v1"))


class Owner(unittest.TestCase):
    UP = {"repo": "a/b"}
    def info(self, **k): return {"full_name": "a/b", "owner": {"id": 1}, "archived": False} | k
    def test_same_owner(self): self.assertIsNone(check_updates.owner_problem(self.UP, 1, self.info()))
    def test_moved(self): self.assertTrue(check_updates.owner_problem(self.UP, 1, self.info(full_name="c/b")))
    def test_same_name_other_account(self): self.assertTrue(check_updates.owner_problem(self.UP, 1, self.info(owner={"id": 2})))
    def test_archived(self): self.assertTrue(check_updates.owner_problem(self.UP, 1, self.info(archived=True)))


class Versions(unittest.TestCase):
    def test_order(self): self.assertGreater(check_updates.number("1.10.0"), check_updates.number("1.9.9"))

    def test_every_pinned_tag_matches_its_pattern(self):
        for f in (ROOT / "apps").glob("*/app.json"):
            up = json.loads(f.read_text()).get("upstream")
            if up:
                self.assertEqual(prepare.version_of(up, up["tag"]), up["version"], f)
                self.assertRegex(up["commit"], r"^[0-9a-f]{40}$")
                for word in ("beta", "alpha", "rc1"):
                    with self.assertRaises(SystemExit): prepare.version_of(up, up["tag"] + "-" + word)

    def test_our_own_change_is_noticed(self):
        folder = ROOT / "apps/rotation"; cfg = json.loads((folder / "app.json").read_text())
        self.assertNotEqual(check_updates.change(folder, cfg), check_updates.change(folder, cfg | {"revision": 99}))


class Fit(unittest.TestCase):
    def test_a_change_that_no_longer_fits_stops(self):
        with tempfile.TemporaryDirectory() as t:
            t = pathlib.Path(t); (t / "a.txt").write_text("one two")
            prepare.apply_edits([{"file": "a.txt", "find": "one", "to": "1"}], t)
            self.assertEqual((t / "a.txt").read_text(), "1 two")
            with self.assertRaises(prepare.DoesNotFit): prepare.apply_edits([{"file": "a.txt", "find": "one", "to": "1"}], t)
            with self.assertRaises(prepare.DoesNotFit): prepare.apply_edits([{"file": "gone.txt", "find": "one", "to": "1"}], t)

    def test_the_store_never_reads_the_unsigned_index(self):
        edits = json.loads((ROOT / "apps/store/app.json").read_text())["edits"]
        self.assertTrue(any("INDEX_V2_ENTRY else null" in e.get("find", "") and e["to"] == "" for e in edits))


class Same(unittest.TestCase):
    def make(self, folder, name, files):
        p = pathlib.Path(folder) / name
        with zipfile.ZipFile(p, "w") as z:
            for k, v in files.items(): z.writestr(k, v)
        return p

    def test_signature_files_may_differ_but_nothing_else(self):
        with tempfile.TemporaryDirectory() as t:
            a = self.make(t, "a", {"classes.dex": "code"})
            self.assertEqual(same.different(a, self.make(t, "b", {"classes.dex": "code", "META-INF/X.RSA": "s"})), [])
            self.assertEqual(same.different(a, self.make(t, "c", {"classes.dex": "evil"})), ["classes.dex"])
            self.assertEqual(same.different(a, self.make(t, "d", {"classes.dex": "code", "classes2.dex": "evil"})), ["classes2.dex"])


class Repo(unittest.TestCase):
    def test_workflows_that_run_others_code_get_no_secret(self):
        text = (ROOT / ".github/workflows/app.yml").read_text()
        self.assertNotIn("secrets", text); self.assertIn("permissions: { contents: read }", text)
        self.assertNotIn("secrets: inherit", (ROOT / ".github/workflows/update.yml").read_text())

    def test_old_android_versions_do_not_break_the_signature_check(self):
        for f in ("tools/release.sh", "tools/collect.sh", "tools/source.py", "pc/sign.ps1"):
            text = (ROOT / f).read_text()
            self.assertEqual(text.count("print-certs"), text.count("min-sdk-version"), f)

    def test_nothing_starts_before_the_store_is_open(self):
        update = (ROOT / ".github/workflows/update.yml").read_text()
        self.assertEqual(update.count("vars.NEXT_STORE_OPEN == 'yes'"), 2)

    def test_actions_are_pinned_by_commit(self):
        import re
        for f in (ROOT / ".github/workflows").glob("*.yml"):
            for use in re.findall(r"uses: (\S+)", f.read_text()):
                self.assertTrue(use.startswith("./") or re.search(r"@[0-9a-f]{40}$", use), f"{f.name}: {use}")


if __name__ == "__main__":
    os.environ.pop("GITHUB_REPOSITORY", None); tell.REPO = ""
    unittest.main()
