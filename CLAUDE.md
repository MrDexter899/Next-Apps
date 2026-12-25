# Next Apps

A family of Android apps: small changes on top of open source originals, plus a few own apps. Public repo.
The owner is not a developer: talk in plain Egyptian Arabic, short, and say why.

## Rules
- Nothing personal in the repo, commits or issues. Examples are made up.
- Never open, copy or modify a closed app. Never use an original's name or logo as ours; keep its licence, credit and link.
- Vault and Auth: name, icon and colours only. Never touch encryption, storage, import or export. No internet permission.
- Never ask for a key or a password, never put one in a file or log. `vault` is signed on the owner's PC only.
- No upstream code in the repo: only `apps/<id>/`. Upstream code runs only in `app.yml`, which has no secrets.
- A security update beats the look: if a look change does not fit, drop it.
- Nothing is published until the variable `NEXT_STORE_OPEN` is `yes`. Only the owner sets it.
- Every bug gets a test. Test only what the change touches.

## Commands
- `python3 tests/test_machine.py` tests the machine itself.
- `tools/prepare.py <app> --channel test --out <new dir>` fetches the original and adds our changes. "DOES NOT FIT" names the change that fails.
- Building needs the Android SDK, so it runs on GitHub: a push builds the apps it touched, or name them in the commit message: `[build: tube,maps]` or `[build: all]`.
- `python3 tools/icons.py && node tools/icons_png.js` redraws the icons. `tools/tracker_list.py` renews Next Web's list.

## How an update travels
`check.yml` (daily) finds a version and lets it age two days → `update.yml`: `app.yml` builds and tests → `decide.py` says go, hold or stop → owner's press if hold → `release.sh` signs → `keep.sh` writes it down → `publish.yml` renews the signed source.

## Add an app
1. `apps/<id>/app.json`: copy a similar one. Pin the full commit. Give the edits an exact text that occurs once.
2. A symbol in `tools/icons.py`, then redraw.
3. `apps/<id>/test.py`: `main` does the app's one main job, `kept` checks the data after an update, `arabic` checks Arabic.
4. Push. Read the report, look at each permission and address, then save them in `apps/<id>/accepted.json`.
5. Add it to the table in README.md.

More: `docs/PLAN.md`, `docs/KEYS.md`, `docs/MOVING.md`, `docs/map/`.
