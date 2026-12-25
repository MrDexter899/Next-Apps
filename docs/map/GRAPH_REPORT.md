# Graph Report - Next Apps  (2026-12-25)

## Corpus Check
- 126 files · ~84,950 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 43 file(s) not represented in the graph (top: .xml 39, .properties 2, .jar 1)
- WARNING: 43 of 172 files seen (25%) have no supported extractor and are missing from this graph entirely. It may look complete while representing only part of the codebase.

## Summary
- 1590 nodes · 2636 edges · 84 communities (60 shown, 24 thin omitted)
- Extraction: 98% EXTRACTED · 2% INFERRED · 0% AMBIGUOUS · INFERRED: 62 edges (avg confidence: 0.8)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- Kind
- Huawei
- SiteActivity.kt
- RouterTest.kt
- time
- Device
- publish.yml
- WidgetProvider
- weather/WidgetProvider.kt
- steps
- keyboard/app.json
- vault/app.json
- test_machine.py
- auth/app.json
- maps/app.json
- share/app.json
- pathlib
- tube/app.json
- rhythm/app.json
- prepare.py
- music/app.json
- app
- down/app.json
- torrent/app.json
- clicker/app.json
- video/app.json
- SettingsActivity.kt
- mifi/MainActivity.kt
- store/app.json
- Judge
- CycleTest
- steps
- fake_router.py
- check_updates.py
- inputs
- with
- steps
- weather/MainActivity.kt
- Page
- rotation/app.json
- Sites.kt
- mifi/app.json
- weather/app.json
- web/app.json
- commit
- AboutActivity.java
- release
- torrent/test.py
- RefreshService.kt
- device
- jobs
- share/test.py
- tell.py
- app.yml
- update.yml
- apps
- steps
- decide
- with
- build.yml
- permissions
- common.ps1
- icons_png.js
- Owner
- start
- Repo
- build.sh
- Versions
- Waiting
- java
- Issues
- Same

## God Nodes (most connected - your core abstractions)
1. `Huawei` - 30 edges
2. `SiteActivity` - 30 edges
3. `Kind` - 28 edges
4. `SettingsActivity` - 27 edges
5. `Device` - 27 edges
6. `TpLink` - 22 edges
7. `Page` - 20 edges
8. `with` - 19 edges
9. `setup()` - 15 edges
10. `Rotation` - 15 edges

## Surprising Connections (you probably didn't know these)
- `link()` --calls--> `Link`  [INFERRED]
  own/mifi/src/main/kotlin/nextapps/mifi/MainActivity.kt → own/mifi/src/main/kotlin/nextapps/mifi/Link.kt
- `link()` --calls--> `Link`  [INFERRED]
  own/mifi/src/test/kotlin/nextapps/mifi/RouterTest.kt → own/mifi/src/main/kotlin/nextapps/mifi/Link.kt
- `connected()` --calls--> `WrongPassword`  [INFERRED]
  own/mifi/src/main/kotlin/nextapps/mifi/MainActivity.kt → own/mifi/src/main/kotlin/nextapps/mifi/Router.kt
- `Link` --calls--> `NotLocal`  [INFERRED]
  own/mifi/src/main/kotlin/nextapps/mifi/Link.kt → own/mifi/src/main/kotlin/nextapps/mifi/Router.kt
- `Row` --references--> `Kind`  [EXTRACTED]
  own/rotation/src/main/kotlin/nextapps/rotation/WidgetProvider.kt → own/rotation/src/main/kotlin/nextapps/rotation/Cycle.kt

## Import Cycles
- None detected.

## Communities (84 total, 24 thin omitted)

### Community 0 - "Kind"
Cohesion: 0.07
Nodes (15): Colors, Cycle, DayCell, Kind, CLEAR, DAY1, LEAVE, WORK (+7 more)

### Community 1 - "Huawei"
Cohesion: 0.07
Nodes (14): Huawei, Refused, Answer, Link, Info, Message, NotLocal, OtherRouter (+6 more)

### Community 2 - "SiteActivity.kt"
Cohesion: 0.05
Nodes (17): App, Rules, Site1, Site10, Site2, Site3, Site4, Site5 (+9 more)

### Community 3 - "RouterTest.kt"
Cohesion: 0.05
Nodes (10): Vault, aes(), Asked, link(), olderTpLink(), plainTpLink(), serve(), stop() (+2 more)

### Community 4 - "time"
Cohesion: 0.05
Nodes (13): main(), main(), main(), field(), keys(), main(), main(), arabic() (+5 more)

### Community 5 - "Device"
Cohesion: 0.11
Nodes (5): Device, Fail, arabic(), step(), update()

### Community 6 - "publish.yml"
Cohesion: 0.05
Nodes (38): concurrency, cancel-in-progress, group, GH_TOKEN, KEYSTORE, NEXT_INDEX_PASSWORD, name, url (+30 more)

### Community 7 - "WidgetProvider"
Cohesion: 0.09
Nodes (4): Scheduler, SystemReceiver, WidgetProvider, Row

### Community 8 - "weather/WidgetProvider.kt"
Cohesion: 0.09
Nodes (7): Source, City, Day, Parse, Weather, WidgetProvider, ParseTest

### Community 9 - "steps"
Cohesion: 0.06
Nodes (34): concurrency, group, GH_TOKEN, ONLY, only, jobs, look, env (+26 more)

### Community 10 - "keyboard/app.json"
Cohesion: 0.06
Nodes (31): apk, classpath, edits, hold, id, images, java, licence (+23 more)

### Community 11 - "vault/app.json"
Cohesion: 0.06
Nodes (31): apk, classpath, hold, id, images, java, key, licence (+23 more)

### Community 12 - "test_machine.py"
Cohesion: 0.12
Nodes (13): Fit, changes(), judge(), main(), protected(), compare(), dex_strings(), main() (+5 more)

### Community 13 - "auth/app.json"
Cohesion: 0.06
Nodes (30): apk, classpath, edits, hold, id, images, java, key (+22 more)

### Community 14 - "maps/app.json"
Cohesion: 0.07
Nodes (29): apk, classpath, dir, edits, id, images, imagesInto, java (+21 more)

### Community 15 - "share/app.json"
Cohesion: 0.07
Nodes (29): apk, before, classpath, command, dropPermissions, edits, gradleDir, id (+21 more)

### Community 16 - "pathlib"
Cohesion: 0.14
Nodes (12): main(), installed(), press(), make_key(), source(), tiny(), aapt2(), badging() (+4 more)

### Community 17 - "tube/app.json"
Cohesion: 0.07
Nodes (29): apk, classpath, colors, values, edits, id, images, java (+21 more)

### Community 18 - "rhythm/app.json"
Cohesion: 0.07
Nodes (28): apk, classpath, codeStep, dropPermissions, edits, id, images, java (+20 more)

### Community 19 - "prepare.py"
Cohesion: 0.11
Nodes (14): apply_edits(), DoesNotFit, fetch(), fill(), load(), main(), overlay(), palette() (+6 more)

### Community 20 - "music/app.json"
Cohesion: 0.07
Nodes (27): apk, classpath, edits, id, images, java, licence, module (+19 more)

### Community 21 - "app"
Cohesion: 0.07
Nodes (28): if, needs, strategy, uses, with, ASKED, BEFORE, MESSAGE (+20 more)

### Community 22 - "down/app.json"
Cohesion: 0.08
Nodes (25): apk, before, classpath, codeStep, edits, id, images, java (+17 more)

### Community 23 - "torrent/app.json"
Cohesion: 0.08
Nodes (25): apk, classpath, edits, id, images, java, licence, module (+17 more)

### Community 24 - "clicker/app.json"
Cohesion: 0.08
Nodes (24): apk, classpath, id, images, java, licence, module, name (+16 more)

### Community 25 - "video/app.json"
Cohesion: 0.08
Nodes (24): apk, classpath, id, images, java, licence, module, name (+16 more)

### Community 27 - "mifi/MainActivity.kt"
Cohesion: 0.13
Nodes (7): connected(), gateway(), link(), NoWifi, onCreate(), wifi(), onCreate()

### Community 28 - "store/app.json"
Cohesion: 0.09
Nodes (22): apk, classpath, edits, id, images, java, licence, module (+14 more)

### Community 29 - "Judge"
Cohesion: 0.14
Nodes (4): Judge, judge(), Manifest, tree()

### Community 31 - "steps"
Cohesion: 0.14
Nodes (21): steps, steps, KEY_PASSWORD, KEYSTORE, TEST, steps, steps, continue-on-error (+13 more)

### Community 32 - "fake_router.py"
Cohesion: 0.13
Nodes (5): H, start(), main(), Quiet, serve()

### Community 33 - "check_updates.py"
Cohesion: 0.17
Nodes (8): api(), change(), first_seen(), main(), number(), owner_problem(), releases(), ripe()

### Community 34 - "inputs"
Cohesion: 0.11
Nodes (19): required, type, default, type, default, type, app, channel (+11 more)

### Community 35 - "with"
Cohesion: 0.11
Nodes (18): with, api-level, arch, cores, disable-animations, disk-size, distribution, emulator-options (+10 more)

### Community 36 - "steps"
Cohesion: 0.11
Nodes (17): jobs, windows, name, on, push, permissions, contents, branches (+9 more)

### Community 38 - "Page"
Cohesion: 0.38
Nodes (5): load(), problem(), reason(), setup(), Page

### Community 39 - "rotation/app.json"
Cohesion: 0.13
Nodes (14): apk, classpath, credit, id, java, licence, module, name (+6 more)

### Community 41 - "mifi/app.json"
Cohesion: 0.14
Nodes (13): apk, classpath, credit, id, java, licence, module, name (+5 more)

### Community 42 - "weather/app.json"
Cohesion: 0.14
Nodes (13): apk, classpath, credit, id, java, licence, module, name (+5 more)

### Community 43 - "web/app.json"
Cohesion: 0.14
Nodes (13): apk, classpath, credit, id, java, licence, module, name (+5 more)

### Community 44 - "commit"
Cohesion: 0.14
Nodes (14): description, required, default, description, required, app, commit, tag (+6 more)

### Community 46 - "release"
Cohesion: 0.15
Nodes (13): cancel-in-progress, group, CHECKED, GH_TOKEN, KEY, SHA, release, concurrency (+5 more)

### Community 47 - "torrent/test.py"
Cohesion: 0.24
Nodes (5): bencode(), main(), kept(), main(), unlock()

### Community 49 - "device"
Cohesion: 0.17
Nodes (12): env, env, if, name, needs, runs-on, timeout-minutes, APP (+4 more)

### Community 50 - "jobs"
Cohesion: 0.17
Nodes (12): environment, if, needs, runs-on, needs, uses, jobs, approve (+4 more)

### Community 51 - "share/test.py"
Cohesion: 0.25
Nodes (3): ask(), main(), make_card()

### Community 52 - "tell.py"
Cohesion: 0.36
Nodes (6): already(), close(), fresh(), gh(), issues(), problem()

### Community 53 - "app.yml"
Cohesion: 0.18
Nodes (9): name, runs-on, timeout-minutes, jobs, build, name, permissions, contents (+1 more)

### Community 54 - "update.yml"
Cohesion: 0.18
Nodes (8): env, APP, COMMIT, TAG, name, run-name, keep.sh script, release.sh script

### Community 55 - "apps"
Cohesion: 0.20
Nodes (10): default, description, required, apps, on, push, workflow_dispatch, branches (+2 more)

### Community 56 - "steps"
Cohesion: 0.31
Nodes (9): steps, steps, STRICT, env, id, if, name, run (+1 more)

### Community 57 - "decide"
Cohesion: 0.22
Nodes (9): if, needs, outputs, runs-on, decide, checked, key, sha (+1 more)

### Community 58 - "with"
Cohesion: 0.43
Nodes (8): with, with, app, channel, commit, java, strict, tag

### Community 59 - "build.yml"
Cohesion: 0.29
Nodes (6): concurrency, cancel-in-progress, group, name, permissions, contents

### Community 60 - "permissions"
Cohesion: 0.43
Nodes (7): permissions, permissions, actions, contents, issues, permissions, permissions

### Community 61 - "common.ps1"
Cohesion: 0.57
Nodes (4): Find-Java(), Get-BuildTools(), Get-Fingerprint(), Read-Password()

### Community 62 - "icons_png.js"
Cohesion: 0.29
Nodes (3): { chromium }, fs, path

### Community 64 - "start"
Cohesion: 0.40
Nodes (5): start, java, if, outputs, runs-on

### Community 66 - "build.sh"
Cohesion: 0.50
Nodes (4): get(), GRADLE_USER_HOME, NEXT_CONFIG, build.sh script

### Community 73 - "java"
Cohesion: 0.67
Nodes (3): java, default, type

## Knowledge Gaps
- **6 isolated node(s):** `DAY1`, `WORK`, `CLEAR`, `LEAVE`, `NEXT_CONFIG` (+1 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 757 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **24 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `jobs` connect `app.yml` to `device`?**
  _High betweenness centrality (0.044) - this node is a cross-community bridge._
- **What connects `DAY1`, `WORK`, `CLEAR` to the rest of the system?**
  _6 weakly-connected nodes found - possible missing edges._
- **Should `Kind` be split into smaller, more focused modules?**
  _Cohesion score 0.07287687334704672 - nodes in this community are weakly interconnected._
- **Why does `jobs` connect `jobs` to `release`, `update.yml`, `decide`, `start`?**
  _High betweenness centrality (0.043) - this node is a cross-community bridge._
- **Should `Huawei` be split into smaller, more focused modules?**
  _Cohesion score 0.07157894736842105 - nodes in this community are weakly interconnected._
- **Should `SiteActivity.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.05109218807848945 - nodes in this community are weakly interconnected._
- **Should `RouterTest.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.05194805194805195 - nodes in this community are weakly interconnected._