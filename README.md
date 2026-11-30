<div align="center">

<img src="assets/n3wroz-interactive-logo.png" alt="N3WROZ Interactive" width="180">

# POFRA IPTV Media Player

**Android • Android TV • Kotlin • AndroidX Media3**

A media player for user-selected local media and user-provided media links or M3U/M3U8 playlists.

**A player, not a content provider.**

[Website](https://n3wroz.com.tr/) · [Product page](https://n3wroz.com.tr/pofra-media-player/) · [Contact](mailto:n3wroz.dev@gmail.com)

</div>

---

![POFRA IPTV Media Player promotional banner](assets/pofra/pofra-promo-banner.png)

## Overview

POFRA IPTV Media Player is designed to play media that users choose themselves: files stored on their devices, direct media links, and M3U/M3U8 playlists supplied by the user.

POFRA does **not** provide TV channels, movies, series, live streams, subscriptions, playlists, or a content catalogue. Users are responsible for the sources they add and for having the necessary rights to access and play that content.

## Features

- Local media playback from files selected by the user
- User-provided media URLs and M3U/M3U8 playlists
- Playback powered by AndroidX Media3 / ExoPlayer, including HLS support
- Saved playlist sources, favourites, and playback history
- Android phone and tablet interface
- Dedicated Android TV interface with remote-control navigation
- Google Cast integration for compatible receivers
- POFRA Connect for transferring media links between supported POFRA devices on the same local network
- Turkish, English, Spanish, and Arabic interface

**POFRA Connect note:** Connect transfers a media URL and title to another POFRA device; it does not mirror the sender's entire screen or upload the media file to a POFRA server. Only connect devices you own or are authorized to use, and use the feature on a trusted local network.

## Screenshots

### Android phone

| Player | Playlists |
|---|---|
| ![Mobile player screen](assets/pofra/mobile-player.jpg) | ![Mobile playlists screen](assets/pofra/mobile-playlists.jpg) |

| Navigation menu | Language settings |
|---|---|
| ![Mobile navigation menu](assets/pofra/mobile-navigation-menu.jpg) | ![Mobile language settings](assets/pofra/mobile-language-settings.jpg) |

| POFRA Connect | Playlist tools |
|---|---|
| ![Mobile Connect dialog](assets/pofra/mobile-connect-dialog.jpg) | ![Playlist tools](assets/pofra/playlist-tools.png) |

### Android TV

| Android TV home | Android TV player |
|---|---|
| ![Android TV home screen](assets/pofra/android-tv-home-screen.jpg) | ![Android TV player](assets/pofra/android-tv-player.png) |

| Android TV menu | Installed app listing |
|---|---|
| ![Android TV menu](assets/pofra/android-tv-menu.png) | ![Android TV app listing](assets/pofra/android-tv-app-list.png) |

### Tablet

| Tablet player | Tablet menu |
|---|---|
| ![Tablet player](assets/pofra/tablet-player.png) | ![Tablet menu](assets/pofra/tablet-menu.png) |

## Project information

| Item | Details |
|---|---|
| Developer brand | N3WROZ Interactive |
| Application name | POFRA IPTV Media Player |
| Application ID | `com.pofra.media` |
| Source version represented here | `1.0.3` |
| Version code represented here | `3` |
| Platforms | Android phones, tablets, and Android TV |
| Website | https://n3wroz.com.tr/ |
| Product page | https://n3wroz.com.tr/pofra-media-player/ |
| Contact | n3wroz.dev@gmail.com |

## Build from source

1. Install Android Studio and the Android SDK components required by this project.
2. Open the repository root folder in Android Studio (the folder containing `settings.gradle.kts`).
3. Allow Gradle Sync to complete and install any SDK components requested by Android Studio.
4. Use the Gradle JDK required by the project's Gradle configuration.
5. Run the `app` configuration on a compatible Android device, emulator, or Android TV device.

The Gradle wrapper is included. On Windows, use `gradlew.bat`; on macOS/Linux, use `./gradlew`.

### Release signing

Private signing material is intentionally not included in this repository. The `key.properties` file, keystore (`.jks` / `.keystore`), and passwords must remain private and outside version control. Configure local release signing on your own machine before creating a signed release build. Never upload signing credentials to GitHub.

## Repository contents

This repository contains the Android Studio project source, Gradle configuration and wrapper, documentation, legal text files, and selected product screenshots. Generated build outputs, local machine configuration, APK/AAB build artifacts, and private signing material are excluded.

## Legal and third-party notices

- POFRA is a media player, not a content provider.
- Users are responsible for the media files, links, and playlists they add.
- Review `LICENSE`, `LICENSE_SCOPE.md`, and `THIRD_PARTY_NOTICES.md` before using or redistributing any project material.
- Third-party libraries and services remain subject to their respective licenses and terms.

## Releases

Installable APK files should be published separately in the repository's **Releases** section, not committed to the source-code tree. Release notes should identify the version, version code, and notable changes.

---

<div align="center">

**N3WROZ Interactive**  
*Ideas into Interactive Experiences.*

</div>
