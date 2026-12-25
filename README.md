# Next Apps

One family of Android apps: one look, no tracking, one store that installs and updates them.

Most of them are small changes on top of open source apps made by other people. All the hard work is theirs. **None of these apps is made or supported by the original projects, so please do not send them questions about a Next app.** If you like one, support its original.

| | App | What it does | Made from | Licence |
|---|---|---|---|---|
| <img src="look/icons/store/icon.png" width="40"> | **Next Store** | Installs and updates the Next family. | [Neo Store](https://github.com/NeoApplications/Neo-Store) by NeoApplications | GPL-3.0 |
| <img src="look/icons/vault/icon.png" width="40"> | **Next Vault** | Keeps passwords in a KeePass file on the phone. No internet. | [KeePassDX](https://github.com/Kunzisoft/KeePassDX) by Jeremy Jamet / Kunzisoft | GPL-3.0 |
| <img src="look/icons/auth/icon.png" width="40"> | **Next Auth** | Two-step login codes. No internet. | [Aegis Authenticator](https://github.com/beemdevelopment/Aegis) by Beem Development | GPL-3.0 |
| <img src="look/icons/keyboard/icon.png" width="40"> | **Next Keyboard** | Arabic and English keyboard without internet. | [HeliBoard](https://github.com/HeliBorg/HeliBoard) by Helium314 and the HeliBoard contributors | GPL-3.0 |
| <img src="look/icons/share/icon.png" width="40"> | **Next Share** | Sends files to devices on the same Wi-Fi. Works with LocalSend. | [LocalSend](https://github.com/localsend/localsend) by Tien Do Nam | Apache-2.0 |
| <img src="look/icons/video/icon.png" width="40"> | **Next Video** | Plays the videos on the phone. | [Next Player](https://github.com/anilbeesetti/nextplayer) by Anil Kumar Beesetti | GPL-3.0 |
| <img src="look/icons/tube/icon.png" width="40"> | **Next Tube** | Watches YouTube without an account or ads. | [NewPipe](https://github.com/TeamNewPipe/NewPipe) by Team NewPipe | GPL-3.0 |
| <img src="look/icons/music/icon.png" width="40"> | **Next Music** | Plays YouTube Music. | [Metrolist](https://github.com/MetrolistGroup/Metrolist) by Metrolist Group | GPL-3.0 |
| <img src="look/icons/rhythm/icon.png" width="40"> | **Next Rhythm** | Plays the music on the phone. | [Rhythm](https://github.com/cromaguy/Rhythm) by Anjishnu Nandi (cromaguy) | GPL-3.0 |
| <img src="look/icons/down/icon.png" width="40"> | **Next Down** | Downloads video and sound from many sites. | [YTDLnis](https://github.com/deniscerri/ytdlnis) by Denis Çerri | GPL-3.0 |
| <img src="look/icons/torrent/icon.png" width="40"> | **Next Torrent** | Downloads torrents. | [LibreTorrent](https://github.com/proninyaroslav/libretorrent) by Yaroslav Pronin | GPL-3.0 |
| <img src="look/icons/maps/icon.png" width="40"> | **Next Maps** | Maps and directions without internet. | [Organic Maps](https://github.com/organicmaps/organicmaps) by the Organic Maps contributors | Apache-2.0 |
| <img src="look/icons/clicker/icon.png" width="40"> | **Next Clicker** | Repeats taps and swipes, and can wait for a picture on the screen. | [Klick'r](https://github.com/Nain57/Smart-AutoClicker) by Kevin Buzeau | GPL-3.0 |
| <img src="look/icons/rotation/icon.png" width="40"> | **Next Rotation** | A month calendar widget for a repeating shift cycle. | written for this family | GPL-3.0 |
| <img src="look/icons/weather/icon.png" width="40"> | **Next Weather** | The weather now and for five days, in a widget. | written for this family | GPL-3.0 |
| <img src="look/icons/mifi/icon.png" width="40"> | **Next MiFi** | Shows a TP-Link pocket router or a Huawei HiLink router: data, messages, devices, battery, restart. | written for this family | GPL-3.0 |
| <img src="look/icons/web/icon.png" width="40"> | **Next Web** | Opens websites, each in its own box, with trackers blocked. | written for this family | GPL-3.0 |

The exact version and commit each app is built from is in `apps/<id>/app.json`, with every change we make to it. The source code of a built app is the original at that commit plus those changes; `tools/prepare.py <id> --channel release --out <new folder>` puts them together.

## What we change
The name, the package id, the icon and the colours. Crash reporters, self-updaters and the trackers of the original are taken out. Nothing is redesigned. In Next Vault and Next Auth nothing else is touched, and neither may use the internet.

## How it works
A daily job on GitHub looks for new versions of the originals, puts our changes on top, builds and tests them on an emulator, and lists each app's permissions, trackers and addresses. Anything new there waits for the owner's approval. [CLAUDE.md](CLAUDE.md) has the commands, [docs/PLAN.md](docs/PLAN.md) the reasons, [docs/KEYS.md](docs/KEYS.md) the keys, [docs/MOVING.md](docs/MOVING.md) how to move passwords and codes safely.

## Licences and credits
Our own code and changes are [GPL-3.0](LICENSE). Each app keeps the licence of its original, shown above and on its About page.

- Weather data by [Open-Meteo.com](https://open-meteo.com/), CC BY 4.0
- Next MiFi learned how the router answers from [tplink-m7200](https://pypi.org/project/tplink-m7200/) (MIT)
- Next Web's list of trackers comes from [EasyList and EasyPrivacy](https://easylist.to/) (GPL-3.0 / CC BY-SA 3.0)

All names and logos of the originals belong to their owners and are used here only to give credit.
