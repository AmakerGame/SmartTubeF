# SmartTubeF Repositories

SmartTubeF uses these repositories:

| Repository | What it is | Link |
|---|---|---|
| **SmartTubeF** | Android TV app for YouTube. Fork of `yuliskov/SmartTube`. | https://github.com/AmakerGame/SmartTubeF |
| **SharedModulesF** | Shared modules and utilities for the app. Fork of `yuliskov/SharedModules`. | https://github.com/AmakerGame/SharedModulesF |
| **MediaServiceCoreF** | Media service and old YouTube API. Fork of `yuliskov/MediaServiceCore`. | https://github.com/AmakerGame/MediaServiceCoreF |
| **youtubeapiandroid** | SmartTubeF API core used by the Android app. | https://github.com/AmakerGame/youtubeapiandroid |

## How they connect

- `SmartTubeF/` — app code. App package: `com.eds.smarttubef`.
- `SharedModules/` is restored from the `SharedModulesF` fork beside the app root and linked in `settings.gradle` as `sharedModulesRoot`.
- `MediaServiceCore/` is restored from the `MediaServiceCoreF` fork beside the app root and linked as `mediaServiceCoreRoot` (playback and legacy API).
- `youtubeapiandroid/api-android/` is linked as module `:smarttubef-api` and is restored by the dependency setup script.
- The new API is used for video descriptions, the **Made with AI** label and the connection test. Its options are in **Settings → General** (Misc, cache time, and Network settings).

## Documents

- [DEVLOG.md](DEVLOG.md) — short work diary.
- [READMEoriginal.md](READMEoriginal.md) — original SmartTube README.
- `youtubeapiandroid/docs/API-FULL.md` — full API description and YouTube web research.
- `youtubeapiandroid/docs/API-YOUTUBE-ANDROID.md` — analysis of the official APK 21.49.128.
