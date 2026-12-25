# Next Apps: plan

Status: approved by the owner on 2026-12-25. Signing: way B. Keyboard updates also wait for approval.

## Apps and pinned versions

| App | From | Version | Commit | Licence | Needs changing |
|---|---|---|---|---|---|
| Next Store | NeoApplications/Neo-Store | 1.3.3 | 37f8ee314be6 | GPL-3.0 | default sources removed, ours pinned |
| Next Vault | Kunzisoft/KeePassDX (libre) | 4.6.3 | e0500775e1d3 | GPL-3.0 | look only |
| Next Auth | beemdevelopment/Aegis | 3.4.3 | d6f4e5925a97 | GPL-3.0 | look only |
| Next Keyboard | HeliBorg/HeliBoard | 4.2 | 0c60dffb03a4 | GPL-3.0 | Arabic + English on, Arabic dictionary bundled |
| Next Clicker | Nain57/Smart-AutoClicker | 4.1.2 | 699bff818519 | GPL-3.0 | non-Play flavour (no Crashlytics, ads or billing) |
| Next Share | localsend/localsend | 1.19.1 | e81861cbb444 | Apache-2.0 | look only, protocol untouched |
| Next Video | anilbeesetti/nextplayer | 0.22.0 | 5197261f28d4 | GPL-3.0 | look only |
| Next Tube | TeamNewPipe/NewPipe | 0.29.3 | 8e15d04efea1 | GPL-3.0 | ACRA and update check removed |
| Next Music | MetrolistGroup/Metrolist (foss) | 14.2.0 | 837bf3e981fe | GPL-3.0 | no Sentry, self-updater off |
| Next Rhythm | cromaguy/Rhythm | 5.7.521.1434 | a5d230d5fe7d | GPL-3.0 | self-updater and install permission off |
| Next Torrent | proninyaroslav/libretorrent | 4.1.1 | ae96f20b9852 | GPL-3.0 | ACRA removed |
| Next Maps | organicmaps/organicmaps (fdroid) | 2026.12.23-1 | 49992715a55a | Apache-2.0 | look only |
| Next Down | deniscerri/ytdlnis, NOT Seal | 1.9.1.1 | 2bec7edf3480 | GPL-3.0 | app self-updater off |

Seal is left out: last release 2024-11-29 (alpha), last stable 2024-10-17; its only recent commits are sponsor lines in the README.

Own apps: Next Rotation (from the owner's source), Next Weather, Next MiFi, Next Web.

### Next Rotation
Starts from the owner's version 3.0 source: plain Android classes, no libraries, one permission (boot).
- Keep: month grid, arrows, tap title for current month, cycle lengths, midnight refresh.
- Add: first run asks for a Report Day (no silent default), Arabic, Next look, light and dark, tests for `Cycle.kt`.
- Add from the brief: editable shift names and colours (fixed in the source today).
- Fix: an override restarts the cycle from its date, although its text says it does not. Make "this day only" the default; keep "restart from here" as a second choice.
- Not built since it was cleaned: build it first, before any change.

### Next Weather
Open-Meteo: no key, no account, non-commercial, data CC BY 4.0 (credit in About). City search by name.

### Next MiFi
Protocol from the MIT client `tplink-m7200` (credited). Proven there: login, status, data used, SMS, restart. Module list also names connected devices. Battery depends on the model. Plain HTTP on the LAN, as the router offers no HTTPS. Password encrypted with Android Keystore.

### Next Web
System WebView, one androidx.webkit profile per site (separate cookies and storage), bundled block list, outside links open in the browser.

## Machine
- `apps/<name>/`: `app.json` (repo, tag, commit, expected signals) + patches + icon. No upstream source in this repo.
- Build job: fetch exact commit, apply patches, build, test. It runs other people's code, so it never holds a key.
- Report per app: permissions, trackers, addresses. Compared with the accepted list; any addition holds the update and opens an issue.
- Also held: original moved owner, patches do not fit, tests fail, version goes backwards.
- Vault and Auth: always held for approval, with a change summary; build fails if INTERNET appears.
- Sign job: separate, no upstream code, main branch only.
- Publish: signed F-Droid index on GitHub Pages; current and previous version, arm64 only.
- Third-party actions pinned by commit. Pre-releases ignored.
- GitHub turns schedules off after 60 days without repo activity: a check warns before that.

## Signing
| Way | Stolen GitHub login | Effort |
|---|---|---|
| A. All keys in GitHub, behind approval | can sign everything, Vault too | lowest |
| B. Family + index keys in GitHub; Vault/Auth key only on the PC (recommended) | cannot sign Vault or Auth | one script per Vault/Auth update |
| C. All keys on the PC | cannot sign anything | PC needed for every update |

Until real keys exist: throwaway keys, package id ending `.test`, "TEST" in the name.

## Phases
0 machine, proven with Next Rotation. 1 Rotation, Weather. 2 Store + source. 3 Vault, Auth. 4 Keyboard, Clicker, Share, Video. 5 Tube, Music, Rhythm, Down, Torrent, Maps. 6 MiFi, Web. 7 full review.

## Tests
GitHub emulators, x86_64: install, open, main job, Arabic and English, update keeps data; widget pictures light and dark. The phone gets arm64, so a last check on the phone is always needed.

## Not proven yet
- No app has been built yet; the Maps build is the heaviest.
- The Arabic dictionary's licence.
- MiFi on the real router; Facebook login inside Next Web.
- Whether the owner's phone counts as certified.
