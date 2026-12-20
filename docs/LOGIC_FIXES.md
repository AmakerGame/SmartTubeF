# Key logic fixes

## 1. Do not cache a network error as "not AI"

Now `ApiCoreManager.finishAiCheck()` caches the response only when the API call succeeded and the settings generation is unchanged:

```java
if (success && settingsGeneration == currentGeneration) {
    cache(videoId, isAi);
}
```

A temporary error no longer pins a false negative result for the video. The UI also does not require reading a successful response back from the cache: the badge is shown even when caching is disabled. The generation number is checked right before the callback, so a late response cannot change the card after settings change.

## 2. Limit background API requests

Card checks, description loading, and the API test use one shared executor: 2 core threads, up to 3 worker threads, and a queue of 64 tasks. Queue overflow is handled without hanging the UI.

This removes creating a separate thread per card.

## 3. Separate the card AI badge from the AI label in video info

`ApiData.isShowAiLabelEnabled()` applies to the text disclosure in the video info dialog. It no longer disables AI badge checks on cards. For cards, the separate UI toggle `MainUIData.isAiBadgeOnCardsEnabled()` is used.

## 4. Filter auto-dubbing consistently

In `TrackSelectorManager`, `dubbed-auto` tracks are removed both from the array used for language selection and from the set returned by the manual audio picker. Filtering runs before the fast path for short lists, so the fallback cannot return hidden tracks.