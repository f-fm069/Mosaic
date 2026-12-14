<div align="center">

<img src="assets/branding/mosaic-banner.png" alt="Mosaic" width="720" />

# Mosaic

**Live TV, movies, series, sports and YouTube in one app for Android TV, Google TV and Fire TV.**

[![Latest release](https://img.shields.io/github/v/release/f-fm069/Mosaic?style=for-the-badge&label=release)](https://github.com/f-fm069/Mosaic/releases/latest)
[![License: GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-blue?style=for-the-badge)](LICENSE)

[What it is](#what-it-is) · [Features](#features) · [Install](#installation) · [Getting started](#getting-started) · [Bugs](#reporting-bugs) · [Credits](#credits)

</div>

> Mosaic is an unofficial fork of [Nuvio One](https://github.com/zoga2o3-ops/Nuvio-One), which is based on [NuvioTV](https://github.com/NuvioMedia/NuvioTV). Licensed under GPL-3.0; the original copyright notices are kept. Not affiliated with NuvioMedia or the Nuvio One project.

---

## What it is

Mosaic is a TV app for your own IPTV playlist (Xtream Codes or M3U). It puts live TV, your provider's movies and series, sports and YouTube in one place, with a menu that stays simple.

The side menu is a slim icon bar on the left, like TiviMate:

**Home · Live TV · Movies · Series · Sports · OneTube · Search · Settings**

Mosaic needs no account. Everything is set up on the TV itself. It ships with no channels or content: it plays what you add.

Some of Mosaic's newer screens are in German only for now. Their German names are given in *italics* below.

---

## Features

### Live TV
- A TiviMate-style TV guide with channel logos, programme info and a preview window.
- Favourites, your own groups, hidden channels and channel name clean-up.
- Catch-up where your provider offers it.

### Movies and series
- **List + grid view** (the default): your lists on the left, the posters of the highlighted list on the right, and the highlighted title above with its picture, year, rating and description.
- At the top of the list: **My List** (*Meine Liste*), **History** (*Verlauf*, started and not finished), **All Movies / All Series** and **Recently Added** (*Zuletzt hinzugefügt*).
- Hold OK on a poster to add it to My List.
- Prefer rows? Switch the view under **Settings → Movies and Series → View** (*Ansicht*).
- Posters and information come from TMDB with your own free API key.

### Manage lists
- **Settings → Manage lists** (*Listen verwalten*) is the one place to show, hide and order your provider's lists, with tabs for TV, Movies and Series.
- List names stay **exactly as your provider sends them**. Nothing is renamed, translated or merged.
- The left column groups lists by how their names start (for example `DE`, `EXYU`, `NETFLIX`). Pick one and show only that group, or search across all lists.
- New lists your provider adds later can appear automatically or stay hidden until you switch them on.

### Sports
- Fixtures, live scores and tables for the teams and leagues you follow, with the matching channels from your playlist.
- Watch a game in the preview window or in Multiview.

### OneTube (YouTube)
- YouTube without the YouTube app, played in Mosaic's own player.
- Sign in with a QR code, or use it signed out. SponsorBlock and DeArrow are built in.

### Backup
- **Settings → Playlists and TV guide → Backup → Create backup** (*Sicherung erstellen*) saves your playlists (with their logins), TV guides, lists, favourites, settings and TMDB key as a file on your phone, by QR code.
- **Restore from phone** brings it back after a reinstall or on another TV.
- The file contains your passwords. Keep it to yourself.

### More, hidden by default
These come from Nuvio One and are still in the app, just not in the menu. Turn them on under **Settings → Menu** if you want them:

- **Music**: YouTube Music, your own music server and local files.
- **Calendar**: upcoming sports events by date.
- **Recordings**: record shows to the TV, USB or a network share.
- **Discover** and **Library** from Nuvio.

---

## Installation

**Mosaic is made for TVs and is used with the remote control. Smartphones and tablets are not supported** (touch input does not work).

The easiest way on a TV is the **[Downloader](https://www.aftvnews.com/downloader/)** app: enter the code and it downloads the latest version.

| Device | Downloader code | Direct link |
|---|---|---|
| Nvidia Shield, most newer Android TV / Google TV boxes (64-bit) | **`9201599`** | [app-full-arm64-v8a-release.apk](https://github.com/f-fm069/Mosaic/releases/latest/download/app-full-arm64-v8a-release.apk) |
| Fire TV Sticks, Chromecast with Google TV, older or budget boxes (32-bit) | **`1363892`** | [app-full-armeabi-v7a-release.apk](https://github.com/f-fm069/Mosaic/releases/latest/download/app-full-armeabi-v7a-release.apk) |
| Not sure (works everywhere, larger download) | | [app-full-universal-release.apk](https://github.com/f-fm069/Mosaic/releases/latest/download/app-full-universal-release.apk) |

The codes always point to the latest release. Allow installs from unknown sources when asked. Mosaic needs **Android 7.0 or newer** (Fire OS 6 or later).

**Which one?** Try the 64-bit version first. If the device says *App not installed*, use the 32-bit one. Many streaming sticks have a 64-bit chip but run a 32-bit system, so they need the 32-bit version. Apps like *CPU-Z* show what a device supports under "Supported ABIs". Fire TV devices with Vega OS can't install Android apps, so Mosaic doesn't run on them.

**Updating:** install the new version **over** the old one. Don't uninstall first, or your settings are gone. Releases are always signed with the same key, so your data stays.

Mosaic has its own package name and installs next to the official Nuvio app without replacing it.

---

## Getting started

1. **Add your playlist:** open **Settings → Playlists and TV guide → Playlists & guides** and choose **Add from phone**. Scan the QR code and type your Xtream Codes login or M3U link on your phone. Add a TV guide (EPG) the same way if your provider doesn't include one.
2. **TMDB key:** for posters and information on movies and series, get a free API key at [themoviedb.org](https://www.themoviedb.org/settings/api) and enter it under **Settings → Movies and Series → TMDB**.
3. **Choose your lists:** open **Settings → Manage lists**, pick your language on the left and show only that group. Do this for TV, Movies and Series.
4. **Sports:** open Sports and press **Follow teams & leagues**.
5. **OneTube:** open OneTube and press **Sign in**, or just browse signed out.
6. **Make a backup:** once everything is set up, use **Create backup** (see [Backup](#backup)).

The first load can take a minute on large providers.

Every remote button for the guide, full screen and Sports is listed in **[CONTROLS.md](CONTROLS.md)**.

---

## Reporting bugs

Please look through the [existing issues](https://github.com/f-fm069/Mosaic/issues) first, then [open a new one](https://github.com/f-fm069/Mosaic/issues/new). Say which device you use, which Mosaic version, what you did and what happened.

If the app crashes, scan the QR code on the crash screen and paste the text into your report. **Never post your playlist link, username or password.**

---

## FAQ

<details>
<summary><b>Does it come with any channels, movies or series?</b></summary>

No. It plays only what you add yourself: your own playlist and TV guide, plus YouTube.
</details>

<details>
<summary><b>Why do my lists have such strange names?</b></summary>

Mosaic shows list names exactly as your provider sends them, on purpose. Use Manage lists to hide the ones you don't need.
</details>

<details>
<summary><b>I reinstalled and everything is gone.</b></summary>

Uninstalling deletes the app's data. Make a backup with Create backup and use Restore from phone after reinstalling. To update, always install over the old version instead.
</details>

<details>
<summary><b>Where are Music and the Calendar?</b></summary>

They're hidden by default to keep the menu simple. Turn them on under **Settings → Menu**.
</details>

---

## Credits

- **[Nuvio One](https://github.com/zoga2o3-ops/Nuvio-One)**, which Mosaic is forked from.
- **[Nuvio](https://github.com/NuvioMedia/NuvioTV)** by the NuvioMedia team, which Nuvio One is built on.
- **[NuvioPlusIPTV](https://github.com/homelessbrian/NuvioPlusIPTV)** by homelessbrian: the Live TV guide, Sports hub, Calendar, recordings and On Demand.
- **[SmartTube](https://github.com/yuliskov/SmartTube) / [MediaServiceCore](https://github.com/yuliskov/MediaServiceCore)** by Yurii Liskov (MIT licence): the YouTube engine. Licence texts are in `mediaservicecore/`.
- **[BitChord](https://github.com/kushagrasinghx/BitChord)** by Kushagra Singh (GPL-3.0): the YouTube Music client and the Music section's design.
- **[SponsorBlock](https://sponsor.ajay.app)** and **[DeArrow](https://dearrow.ajay.app)** by Ajay Ramachandran and their communities (CC BY-NC-SA 4.0).
- Sports data from ESPN's public feed, [TheSportsDB](https://www.thesportsdb.com), [FotMob](https://www.fotmob.com) (unofficial) and other public sources. Guide and list design inspired by TiviMate.
- Built with Kotlin, Jetpack Compose, TV Material 3 and Media3 / ExoPlayer.

This product uses the TMDB API but is not endorsed or certified by TMDB.

This is an unofficial fork. It is **not affiliated with or endorsed by NuvioMedia, Nuvio One, NuvioPlusIPTV, SmartTube, SponsorBlock, DeArrow, TiviMate, Google or YouTube**. YouTube is a trademark of Google LLC. Please report Mosaic issues here, not to those projects.

## Building

You need JDK 17 and the Android SDK. Copy `local.example.properties` to `local.properties`, fill in the services you use, then run:

```
./gradlew :app:assembleFullDebug
```

## Legal

Mosaic is a client-side player. It does not host, store or distribute any media, and it ships with no channels, playlists or content sources. Only use sources you own or are authorized to access.

Licensed under the **GNU General Public License v3.0**, like upstream Nuvio. See [LICENSE](LICENSE). If you share a build, share its source too.
