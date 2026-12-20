# SmartTubeF Devlog

Short work diary. Newest entries go first.

## 2026-12-20

### Comment posting support in the API core

- Added optional authentication to `InnerTubeClient`: `setCookieString()` and `setSapisid()`. When set, requests send the `Cookie` and `SAPISIDHASH` Authorization headers.
- Added methods: `getCommentsContinuationToken(videoId)`, `getCreateCommentParams(continuation)`, `createComment(videoId, text)`, `createCommentReply(createReplyParams, text)`.
- Implemented the 3-step Innertube flow (next -> comments section -> create_comment) verified live with cookies.
- WEB client now sends `X-YouTube-Client-Name: 1`.
- Could not compile (no JDK available in this environment); code reviewed for syntax.

## 2026-12-15

### AI badge in the interface

- Video cards: when a card gets focus, the app checks the video with the web API once. AI videos show a purple `AI` badge before the duration. Results are cached in memory (max 400 items).
- Video info dialog (card menu and player): AI disclosure now goes first, starts with `✦`, and the dialog title gets an `· AI` suffix.
- Added short string `api_ai_badge` to all 50 `strings.xml` files (`ШІ` for Ukrainian and Belarusian, `ИИ` for Russian, `AI` for the rest).
- Helper script: `fork/youtubeapiandroid/tools/add_ai_badge_string.py`.
- Rebuilt and installed the debug APK on the TV box.

### Full professional translation

- Rewrote all 26 SmartTubeF API strings in all 49 locales. Removed machine-like wording (for example German „Timeout anfordern“, Russian «Запросить тайм-аут»).
- Filled 100 missing Romanian/Moldovan strings in `values-mo` from `values-ro`.
- Translated 57 English leftovers in Thai and a few real gaps in German, Dutch, Brazilian Portuguese, Bulgarian, Hungarian, Slovenian and Latvian.
- Translation data and the apply script are in `fork/youtubeapiandroid/tools/apply_api_translations.py` and `api_tr_part*.json`.
- Checked all 49 `strings.xml` files: XML valid, 0 missing keys, placeholders kept.
- Rebuilt and installed the debug APK on the TV box.

### Move API settings into General

- Removed the separate **SmartTubeF API** item from the settings list.
- Deleted `ApiSettingsPresenter.java`.
- Moved all API options into **Settings → General**:
  - **Misc** category: `Use new API core`, `Prefer direct video URLs`, `Show AI label`, `Cache API answers`.
  - **Misc** section: `Cache time` radio category (1, 5, 10, 30 min).
  - **Network settings** screen: `Fallback API host`, `Request timeout`, `Request attempts`, `Test new API`.
- No changes to `ApiData` storage keys, so existing settings keep their values.
- Rebuilt debug APK `0.1.0-alpha` and installed it on the TV box.
- Docs (`README.md`, `REPOSITORIES.md`, `DEVLOG.md`) switched to English.

### Test APK on TV box

- Installed `SmartTubeF_beta_0.1.0-alpha_armeabi-v7a.apk` on `192.168.0.153:5555` (X96Max_Plus_Ultra, Android 11, armeabi-v7a).
- Package `com.eds.smarttubef.beta`, versionCode 2490, versionName `0.1.0-alpha`.
- App started and opened `BrowseActivity`; no errors in logcat.

### Repository cleanup

- Deleted the empty GitHub repo `AmakerGame/youtubeapiandroid` on request.
- Removed dead links from docs. The API code stays local in `fork/youtubeapiandroid` and builds as `:smarttubef-api`.

## 2026-12-14

### API research

- Studied the official YouTube APK 21.49.128 (`original/youtube-21-49-128.apk`): dex strings, resources, live InnerTube probes.
- Studied the YouTube web player for the **Made with AI** label: `videoPrimaryInfoRenderer.badges[]` and `howThisWasMadeSectionViewModel`.
- Added `WebInfo`, `getWebInfo`, `getWatchWeb` and `WEB_INFO_MASK` to SmartTubeCore.
- Extended the verifier (`tools/verify_core_api.py`) to 18 checks; all pass.

### App integration

- Connected `fork/youtubeapiandroid/api-android` to SmartTubeF as `:smarttubef-api`.
- Added `ApiData` (settings storage) and `ApiCoreManager` (core calls).
- Video info now uses the new API core for descriptions and AI labels (`VideoMenuPresenter`, `PlayerUIController`).
- Translated all new strings into all 49 app locales.
- Built debug APK `0.1.0-alpha` (versionCode 2490) for all ABIs.


## Bug list sorted
- Sorted `SmartTube_open_bugs.md` (412 issues) into Easy/Medium/Hard sections by keyword heuristic.

## Easy bugs review
- #5973 typo string not found in fork source (upstream). #6602/#6340/#6229 require upstream code.

## Easy section removed
- Removed Easy section (4 items) from SmartTube_open_bugs.md as not applicable to fork.

## Bug list translated
- Translated Medium (239) and Hard (169) issue descriptions to Ukrainian in SmartTube_open_bugs.md. Easy section removed.
