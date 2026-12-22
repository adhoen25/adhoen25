# ADUN MUSIC PLAYER

A native offline Android music player built with **Kotlin**, **Jetpack Compose**, and **AndroidX Media3 (ExoPlayer + MediaSessionService)**.

## Stage 1 MVP Features

- **Local Audio Library Scanner**: Scans device storage via Android `MediaStore` and discovers **MP3**, **FLAC**, **WAV**, and **M4A** audio files.
- **Metadata & Artwork Display**: Displays song title, artist, album, format badge, file size, duration, and embedded/MediaStore album artwork.
- **Dark Audiophile UI**: Modern dark-themed Material 3 interface built with Jetpack Compose featuring a persistent mini-player bar and a full-screen **Now Playing** screen with interactive seek scrubbing, shuffle, repeat (`Off` / `All` / `One`), and an **Up Next** queue viewer.
- **Four-Tab Navigation**:
  - **Home**: Collection overview, quick Play All / Shuffle actions, recently added carousel, format filter chips (`MP3`, `FLAC`, `WAV`, `M4A`), and full track list.
  - **Search**: Instant local search across song title, artist, album, and audio format.
  - **Library**: Browse by **Songs** (with sorting), **Albums** (2-column art grid + album detail view), and **Artists** (with artist detail view).
  - **Downloads**: Automatically lists local audio tracks stored in the device's `Download` directory for offline playback.
- **Background Playback & System Controls**:
  - Powered by `PlaybackService` (`MediaSessionService` + `ExoPlayer`) with `mediaPlayback` foreground service support.
  - Media notification and lock-screen transport controls (`Play`, `Pause`, `Next`, `Previous`, `Seek`) plus automatic audio-focus and headphone-unplug handling.
- **Cross-Version Android Permissions**:
  - Android 13+ (API 33+): `READ_MEDIA_AUDIO` and `POST_NOTIFICATIONS`.
  - Android 12 and below (API 26–32): `READ_EXTERNAL_STORAGE`.

> **Stage 1 Scope Note:** Online streaming and remote music downloading are intentionally not implemented in this release. Stage 1 focuses strictly on a fast, reliable offline music player MVP.

---

## Tech Stack

| Component | Technology / Version |
| :--- | :--- |
| Language | Kotlin `2.1.21` |
| UI Toolkit | Jetpack Compose (Material 3, BOM `2025.06.01`) |
| Navigation | Navigation Compose `2.9.0` |
| Audio Playback | AndroidX Media3 `1.7.1` (`media3-exoplayer`, `media3-session`, `media3-common`) |
| Build System | Android Gradle Plugin `8.9.3`, Gradle `8.13` |
| SDK Levels | `minSdk 26` (Android 8.0) · `targetSdk 35` · `compileSdk 35` |
| JVM Target | Java `17` |

---

## Project Structure

```text
app/src/main/java/com/adun/musicplayer/
├── AdunMusicApplication.kt           # Dependency container & Application entry
├── MainActivity.kt                   # Edge-to-edge Compose activity host
├── data/
│   ├── model/                        # AudioFormat, Song, Album, Artist
│   ├── repository/                   # MusicRepository & LocalMusicRepository
│   └── scanner/                      # LocalAudioScanner & MediaStoreQueryHelper
├── playback/
│   ├── PlaybackService.kt            # Media3 MediaSessionService foreground service
│   ├── PlaybackController.kt         # MediaController wrapper & position ticker
│   ├── PlaybackState.kt              # Immutable playback state
│   └── RepeatMode.kt                 # OFF / ALL / ONE cycle
└── ui/
    ├── AdunMusicApp.kt               # NavHost, MiniPlayerBar, permission handling
    ├── MainViewModel.kt              # Screen state & playback delegation
    ├── components/                   # AlbumArtImage, SongListItem, MiniPlayerBar, badges
    ├── navigation/                   # Home, Search, Library, Downloads routes
    ├── permissions/                  # Cross-API runtime permission helpers
    ├── screens/
    │   ├── home/                     # HomeScreen
    │   ├── search/                   # SearchScreen
    │   ├── library/                  # LibraryScreen (Songs, Albums, Artists)
    │   ├── downloads/                # DownloadsScreen (local Download folder)
    │   └── player/                   # NowPlayingSheet (full-screen player & queue)
    └── theme/                        # Obsidian dark color palette & typography
```

---

## Setup & Build Instructions

### Prerequisites

- **JDK 17** or **JDK 21** (configured in Android Studio or `JAVA_HOME`)
- **Android SDK** with **Android 15 (API 35)** platform and build tools installed
- **Android Studio** (Meerkat / Narwhal or newer recommended)

### Open in Android Studio

1. Clone this repository:
   ```bash
   git clone https://github.com/adhoen25/adhoen25.git
   cd adhoen25
   ```
2. Open the root directory in **Android Studio** (`File -> Open...`).
3. Let Gradle sync using the included Gradle Wrapper (`gradle/wrapper`).
4. Select an Android emulator or physical device (API 26+) and click **Run `app`**.

### Build & Test via Command Line

Ensure `ANDROID_HOME` (or `sdk.dir` in `local.properties`) points to your Android SDK, then run:

```bash
# Run local JVM unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Run Android Lint checks
./gradlew lintDebug

# Install debug build on a connected device/emulator
./gradlew installDebug
```

The compiled debug APK will be generated at:
`app/build/outputs/apk/debug/app-debug.apk`
