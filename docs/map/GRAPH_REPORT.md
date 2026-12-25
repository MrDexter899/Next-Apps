# Graph Report - Next Apps  (2026-12-25)

## Corpus Check
- 125 files · ~84,402 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 43 file(s) not represented in the graph (top: .xml 39, .properties 2, .jar 1)
- WARNING: 43 of 171 files seen (25%) have no supported extractor and are missing from this graph entirely. It may look complete while representing only part of the codebase.

## Summary
- 1588 nodes · 2631 edges · 87 communities (60 shown, 27 thin omitted)
- Extraction: 98% EXTRACTED · 2% INFERRED · 0% AMBIGUOUS · INFERRED: 62 edges (avg confidence: 0.8)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- Kind
- SiteActivity.kt
- Huawei
- time
- Device
- publish.yml
- weather/WidgetProvider.kt
- WidgetProvider
- steps
- keyboard/app.json
- vault/app.json
- auth/app.json
- maps/app.json
- share/app.json
- tube/app.json
- music/app.json
- rhythm/app.json
- app
- down/app.json
- torrent/app.json
- prepare.py
- clicker/app.json
- video/app.json
- mifi/MainActivity.kt
- store/app.json
- CycleTest
- inputs
- report.py
- Judge
- steps
- RouterTest.kt
- pathlib
- Page.kt
- with
- steps
- check_updates.py
- Page
- sys
- subprocess
- Sites.kt
- rotation/app.json
- test_machine.py
- mifi/app.json
- weather/app.json
- web/app.json
- weather/MainActivity.kt
- commit
- AboutActivity.java
- Vault.kt
- release
- RefreshService.kt
- update.yml
- jobs
- share/test.py
- tell.py
- start
- os
- apps
- steps
- decide
- build
- device
- with
- app.yml
- common.ps1
- icons_png.js
- Owner
- H
- Repo
- build.sh
- Versions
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
- `MainActivity` --references--> `Page`  [EXTRACTED]
  own/weather/src/main/kotlin/nextapps/weather/MainActivity.kt → own/shared/src/main/kotlin/nextapps/shared/Page.kt

## Import Cycles
- None detected.

## Communities (87 total, 27 thin omitted)

### Community 0 - "Kind"
Cohesion: 0.06
Nodes (16): Colors, Cycle, DayCell, Kind, CLEAR, DAY1, LEAVE, WORK (+8 more)

### Community 1 - "SiteActivity.kt"
Cohesion: 0.05
Nodes (17): App, Rules, Site1, Site10, Site2, Site3, Site4, Site5 (+9 more)

### Community 2 - "Huawei"
Cohesion: 0.08
Nodes (14): Huawei, Refused, Answer, Link, Info, Message, NotLocal, OtherRouter (+6 more)

### Community 3 - "time"
Cohesion: 0.05
Nodes (15): main(), main(), main(), field(), keys(), main(), awake(), press() (+7 more)

### Community 4 - "Device"
Cohesion: 0.10
Nodes (5): Device, Fail, arabic(), step(), update()

### Community 5 - "publish.yml"
Cohesion: 0.05
Nodes (38): concurrency, cancel-in-progress, group, GH_TOKEN, KEYSTORE, NEXT_INDEX_PASSWORD, name, url (+30 more)

### Community 6 - "weather/WidgetProvider.kt"
Cohesion: 0.09
Nodes (7): Source, City, Day, Parse, Weather, WidgetProvider, ParseTest

### Community 7 - "WidgetProvider"
Cohesion: 0.10
Nodes (3): Scheduler, SystemReceiver, WidgetProvider

### Community 8 - "steps"
Cohesion: 0.06
Nodes (34): concurrency, group, GH_TOKEN, ONLY, only, jobs, look, env (+26 more)

### Community 9 - "keyboard/app.json"
Cohesion: 0.06
Nodes (31): apk, classpath, edits, hold, id, images, java, licence (+23 more)

### Community 10 - "vault/app.json"
Cohesion: 0.06
Nodes (31): apk, classpath, hold, id, images, java, key, licence (+23 more)

### Community 11 - "auth/app.json"
Cohesion: 0.06
Nodes (30): apk, classpath, edits, hold, id, images, java, key (+22 more)

### Community 12 - "maps/app.json"
Cohesion: 0.07
Nodes (29): apk, classpath, dir, edits, id, images, imagesInto, java (+21 more)

### Community 13 - "share/app.json"
Cohesion: 0.07
Nodes (29): apk, before, classpath, command, dropPermissions, edits, gradleDir, id (+21 more)

### Community 14 - "tube/app.json"
Cohesion: 0.07
Nodes (29): apk, classpath, colors, values, edits, id, images, java (+21 more)

### Community 15 - "music/app.json"
Cohesion: 0.07
Nodes (28): apk, classpath, edits, id, images, java, licence, module (+20 more)

### Community 16 - "rhythm/app.json"
Cohesion: 0.07
Nodes (28): apk, classpath, codeStep, dropPermissions, edits, id, images, java (+20 more)

### Community 17 - "app"
Cohesion: 0.07
Nodes (28): if, needs, strategy, uses, with, ASKED, BEFORE, MESSAGE (+20 more)

### Community 18 - "down/app.json"
Cohesion: 0.08
Nodes (25): apk, before, classpath, codeStep, edits, id, images, java (+17 more)

### Community 19 - "torrent/app.json"
Cohesion: 0.08
Nodes (25): apk, classpath, edits, id, images, java, licence, module (+17 more)

### Community 20 - "prepare.py"
Cohesion: 0.12
Nodes (13): apply_edits(), DoesNotFit, fetch(), fill(), load(), main(), overlay(), palette() (+5 more)

### Community 21 - "clicker/app.json"
Cohesion: 0.08
Nodes (24): apk, classpath, id, images, java, licence, module, name (+16 more)

### Community 22 - "video/app.json"
Cohesion: 0.08
Nodes (24): apk, classpath, id, images, java, licence, module, name (+16 more)

### Community 23 - "mifi/MainActivity.kt"
Cohesion: 0.13
Nodes (7): connected(), gateway(), link(), NoWifi, onCreate(), wifi(), onCreate()

### Community 24 - "store/app.json"
Cohesion: 0.09
Nodes (22): apk, classpath, edits, id, images, java, licence, module (+14 more)

### Community 26 - "inputs"
Cohesion: 0.09
Nodes (22): required, type, default, type, default, type, app, channel (+14 more)

### Community 27 - "report.py"
Cohesion: 0.18
Nodes (12): changes(), judge(), main(), protected(), badging(), compare(), dex_strings(), main() (+4 more)

### Community 28 - "Judge"
Cohesion: 0.15
Nodes (4): Judge, judge(), Manifest, tree()

### Community 29 - "steps"
Cohesion: 0.14
Nodes (21): steps, steps, KEY_PASSWORD, KEYSTORE, TEST, steps, steps, continue-on-error (+13 more)

### Community 30 - "RouterTest.kt"
Cohesion: 0.16
Nodes (9): aes(), Asked, link(), olderTpLink(), plainTpLink(), serve(), stop(), tpAnswer() (+1 more)

### Community 31 - "pathlib"
Cohesion: 0.20
Nodes (7): bencode(), main(), main(), aapt2(), main(), sdk(), signer()

### Community 34 - "with"
Cohesion: 0.11
Nodes (18): with, api-level, arch, cores, disable-animations, disk-size, distribution, emulator-options (+10 more)

### Community 35 - "steps"
Cohesion: 0.11
Nodes (17): jobs, windows, name, on, push, permissions, contents, branches (+9 more)

### Community 36 - "check_updates.py"
Cohesion: 0.20
Nodes (8): api(), change(), first_seen(), main(), number(), owner_problem(), releases(), ripe()

### Community 37 - "Page"
Cohesion: 0.38
Nodes (5): load(), problem(), reason(), setup(), Page

### Community 38 - "sys"
Cohesion: 0.17
Nodes (4): start(), main(), Quiet, serve()

### Community 39 - "subprocess"
Cohesion: 0.23
Nodes (7): main(), make_key(), source(), tiny(), kept(), main(), unlock()

### Community 41 - "rotation/app.json"
Cohesion: 0.13
Nodes (14): apk, classpath, credit, id, java, licence, module, name (+6 more)

### Community 42 - "test_machine.py"
Cohesion: 0.16
Nodes (4): Fit, Waiting, different(), files()

### Community 43 - "mifi/app.json"
Cohesion: 0.14
Nodes (13): apk, classpath, credit, id, java, licence, module, name (+5 more)

### Community 44 - "weather/app.json"
Cohesion: 0.14
Nodes (13): apk, classpath, credit, id, java, licence, module, name (+5 more)

### Community 45 - "web/app.json"
Cohesion: 0.14
Nodes (13): apk, classpath, credit, id, java, licence, module, name (+5 more)

### Community 47 - "commit"
Cohesion: 0.14
Nodes (14): description, required, default, description, required, app, commit, tag (+6 more)

### Community 50 - "release"
Cohesion: 0.15
Nodes (13): cancel-in-progress, group, CHECKED, GH_TOKEN, KEY, SHA, release, concurrency (+5 more)

### Community 52 - "update.yml"
Cohesion: 0.17
Nodes (9): env, APP, COMMIT, TAG, name, permissions, run-name, keep.sh script (+1 more)

### Community 53 - "jobs"
Cohesion: 0.17
Nodes (12): environment, if, needs, runs-on, needs, uses, jobs, approve (+4 more)

### Community 54 - "share/test.py"
Cohesion: 0.25
Nodes (3): ask(), main(), make_card()

### Community 55 - "tell.py"
Cohesion: 0.36
Nodes (6): already(), close(), fresh(), gh(), issues(), problem()

### Community 56 - "start"
Cohesion: 0.24
Nodes (11): permissions, start, java, actions, contents, issues, permissions, if (+3 more)

### Community 57 - "os"
Cohesion: 0.20
Nodes (6): concurrency, cancel-in-progress, group, name, permissions, contents

### Community 58 - "apps"
Cohesion: 0.20
Nodes (10): default, description, required, apps, on, push, workflow_dispatch, branches (+2 more)

### Community 59 - "steps"
Cohesion: 0.31
Nodes (9): steps, steps, STRICT, env, id, if, name, run (+1 more)

### Community 60 - "decide"
Cohesion: 0.22
Nodes (9): if, needs, outputs, runs-on, decide, checked, key, sha (+1 more)

### Community 62 - "build"
Cohesion: 0.25
Nodes (8): env, name, runs-on, timeout-minutes, COMMIT, NEXT_CHANNEL, TAG, build

### Community 63 - "device"
Cohesion: 0.25
Nodes (8): env, if, name, needs, runs-on, timeout-minutes, APP, device

### Community 64 - "with"
Cohesion: 0.43
Nodes (8): with, with, app, channel, commit, java, strict, tag

### Community 65 - "app.yml"
Cohesion: 0.29
Nodes (5): jobs, name, permissions, contents, sign_test.sh script

### Community 66 - "common.ps1"
Cohesion: 0.57
Nodes (4): Find-Java(), Get-BuildTools(), Get-Fingerprint(), Read-Password()

### Community 67 - "icons_png.js"
Cohesion: 0.29
Nodes (3): { chromium }, fs, path

### Community 71 - "build.sh"
Cohesion: 0.50
Nodes (4): get(), GRADLE_USER_HOME, NEXT_CONFIG, build.sh script

## Knowledge Gaps
- **6 isolated node(s):** `DAY1`, `WORK`, `CLEAR`, `LEAVE`, `NEXT_CONFIG` (+1 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 756 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **27 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `jobs` connect `app.yml` to `build`, `device`?**
  _High betweenness centrality (0.044) - this node is a cross-community bridge._
- **What connects `DAY1`, `WORK`, `CLEAR` to the rest of the system?**
  _6 weakly-connected nodes found - possible missing edges._
- **Should `Kind` be split into smaller, more focused modules?**
  _Cohesion score 0.06354515050167224 - nodes in this community are weakly interconnected._
- **Why does `jobs` connect `jobs` to `release`, `update.yml`, `start`, `decide`?**
  _High betweenness centrality (0.042) - this node is a cross-community bridge._
- **Should `SiteActivity.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.05109218807848945 - nodes in this community are weakly interconnected._
- **Should `Huawei` be split into smaller, more focused modules?**
  _Cohesion score 0.076103500761035 - nodes in this community are weakly interconnected._
- **Should `time` be split into smaller, more focused modules?**
  _Cohesion score 0.052244897959183675 - nodes in this community are weakly interconnected._