# SmartTubeF Repositories

SmartTubeF uses these repositories (our F repos):

| Repository | What it is | Link |
|---|---|---|
| **SmartTubeF** | Android TV app for YouTube. Fork of `yuliskov/SmartTube`. | https://github.com/AmakerGame/SmartTubeF |
| **SharedModulesF** | Shared modules and utilities for the app. Fork of `yuliskov/SharedModules`. | https://github.com/AmakerGame/SharedModulesF |
| **MediaServiceCoreF** | Media service and old YouTube API. Fork of `yuliskov/MediaServiceCore`. | https://github.com/AmakerGame/MediaServiceCoreF |

## How they connect

- `fork/SmartTubeF` — app code. App package: `com.eds.smarttubef`.
- `fork/SharedModulesF` is linked in `SmartTubeF/settings.gradle` as `sharedModulesRoot`.
- `fork/MediaServiceCoreF` is linked as `mediaServiceCoreRoot` (playback and old API).
- `fork/youtubeapiandroid/api-android` is linked to `SmartTubeF` as module `:smarttubef-api`. It is a local folder; there is no separate GitHub repository.
- The new API is used for video descriptions, the **Made with AI** label and the connection test. Its options are in **Settings → General** (Misc, cache time, and Network settings).

## Documents

- [DEVLOG.md](DEVLOG.md) — short work diary.
- [READMEoriginal.md](READMEoriginal.md) — original SmartTube README.
- `fork/youtubeapiandroid/docs/API-FULL.md` — full API description and YouTube web research.
- `fork/youtubeapiandroid/docs/API-YOUTUBE-ANDROID.md` — analysis of the official APK 21.49.128.
