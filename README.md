# SmartTubeF

A fork of the YouTube client for Android TV with a new API core, fixes and extra settings.

Test build version: **0.1.0-alpha**

## Repositories

- [SmartTubeF](https://github.com/AmakerGame/SmartTubeF) — the app
- [SharedModulesF](https://github.com/AmakerGame/SharedModulesF) — shared modules and utilities (checked out as `SharedModules/`)
- [MediaServiceCoreF](https://github.com/AmakerGame/MediaServiceCoreF) — media service and legacy API (checked out as `MediaServiceCore/`)
- [youtubeapiandroid](https://github.com/AmakerGame/youtubeapiandroid) — SmartTubeF API core

## First-time setup

This source archive does not bundle the three external Git repositories. Before opening the project in Android Studio, run one of these scripts from the project root. They place the forked repositories in the legacy directory names required by the pinned Gradle scripts (`SharedModules` and `MediaServiceCore`):

- Windows: `prepare-dependencies.bat`
- Linux/macOS: `./prepare-dependencies.sh`

The scripts check out the dependency revisions recorded for this project, rather than silently taking whatever happens to be newest. Git must be installed and the computer needs network access for the first setup.

Use JDK 17 and Android SDK Platform 34. The pinned shared-module revision specifies Build Tools 30.0.3, while the API module specifies Build Tools 34.0.0; install both in SDK Manager. Then open the project root in Android Studio and let Gradle sync. The project uses the included Gradle 7.5 wrapper.

## Build

On Windows:

```bat
gradlew.bat assembleStbetaDebug
```

On Linux/macOS:

```bash
./gradlew assembleStbetaDebug
```

Other product flavors are `ststable` and `stfdroid`.

## Documentation

- [docs/DEVLOG.md](docs/DEVLOG.md) — short work diary
- [docs/REPAIR_REPORT.md](docs/REPAIR_REPORT.md) — source review, fixes and validation results
- [docs/LOGIC_FIXES.md](docs/LOGIC_FIXES.md) — key logic changes explained
- [docs/LOGIC_FIXES.patch](docs/LOGIC_FIXES.patch) — unified source diff
- [docs/REPOSITORIES.md](docs/REPOSITORIES.md) — repository layout
- [docs/READMEoriginal.md](docs/READMEoriginal.md) — original SmartTube README
