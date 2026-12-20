# SmartTubeF — second-pass review report

Date: December 20, 2026.

## What was found and fixed

1. **Negative AI check result after a network failure.** Earlier, a failed request could turn into a cached `false`, so a temporary network problem looked like a confirmed absence of the AI label. Now the cache is updated only after a successful response; a failed request can be retried.

2. **Unlimited API thread creation.** Card checks, description loading, and the API test used a shared executor: 2 core / up to 3 worker threads and a queue of 64 tasks. Overflow is handled as a task error, not by creating new threads.

3. **Badge did not show with the API cache disabled.** The UI checked `isAiVideoKnown()` after the response and required `true` in the cache; when the cache was disabled, a successful check never showed the badge. Now the UI uses a positive callback, and the manager checks the settings generation before delivering it, so caching is not a condition for showing.

4. **Settings listener could be collected by the GC.** `DataChangeBase` stores callbacks with weak references. `ApiCoreManager` now holds a strong reference to `mSettingsChangeListener`, so changing parameters reliably clears the API cache and stale requests.

5. **Stale API responses after settings change.** A settings generation number was added. An AI check, description, or API test result cannot update the UI after settings change; the generation is checked before caching and right before the callback on the main thread.

6. **Wrong link between two AI toggles.** The "Show AI label in video info" parameter wrongly blocked AI badges on cards. Now that parameter controls the text in video info, and card badges depend on their own toggle and API availability.

7. **Extra card checks while scrolling.** The AI badge request starts only for the card in focus. After a ViewHolder is reused, the callback checks that the card is still bound to the same video.

8. **AI dubbing was not filtered in all scenarios.** `dubbed-auto` tracks could remain in the manual audio track list; short lists bypassed the filter; the fallback path returned the original tracks. Now hidden tracks are removed before the fast return and the fallback selection, and the manual selection list is filtered without changing ExoPlayer's internal set.

9. **Hiding the badge blocked description loading.** If the player badge was disabled but old metadata had no description, the app did not query the new API. Now description loading is independent of badge display; if the description already exists and the badge is hidden, no extra network request is made.

10. **Dialog could show the previous video's description.** After an async request, the menu or current video could change. Both dialogs now check the requested video ID before showing the result.

11. **Dependency restoration after ZIP.** `.gitmodules` was brought in line with the F repositories that match the pinned commit hashes. The Windows/Linux scripts accept empty submodule directories left after ZIP extraction, but do not delete directories with content or another Git repository.

12. **API settings persistence compatibility.** `ApiData` initialization was synchronized, a fallback to the passed `Context` was added, and numeric parameters are clamped to allowed values.

13. **Test TTML files.** Fixed 13 invalid XML fixture files used by the ExoPlayer tests.

14. **Stale metadata before the API request.** `VideoMenuPresenter` reuses the menu. The video and its ID are now captured before the first metadata request; the response is rejected after each async stage if the menu is already open for another video.

15. **Settings change during queue or dialog display.** A request waiting in the queue now checks the settings generation before starting the network call. Before the callback, API availability and the AI label toggle state are rechecked. For an already bound card, the default badge is restored after the API or the cards option is disabled.

16. **Empty description blocked fallback loading.** A whitespace-only string was previously treated as a ready description and stopped the move to format metadata or the new API. Now empty and whitespace-only values are treated as a missing description in the menu, the player, and `VideoExtras`.

## Checks performed

- 819 XML files parsed successfully by an XML parser.
- 745 Android resource XML files parsed successfully; additionally 462 `values*` files checked — no duplicate `type/name` within a single file.
- 2 JSON files parsed successfully.
- `prepare-dependencies.sh` passes `bash -n`.
- `.gitmodules` is readable by the Git config parser; URLs match the F repositories.
- Archive structure compared with the initial ZIP: no missing files among non-generated files outside `.git`, Gradle/build caches, and `local.properties`; differences recorded in 29 paths (code, configuration, scripts, and documentation).
- A `javac` syntax check showed no syntax errors, but the compiler has no Android SDK or dependencies, so this is **not a compilation**.

## What could not be confirmed

Full Gradle sync, Android Lint, unit tests, and APK build could not be performed: the Android SDK is unavailable in this environment, and Gradle Wrapper 7.5 cannot download its distribution from `services.gradle.org`. Therefore it is not claimed that the APK built or that all runtime scenarios were verified on real Android TV devices.

This report records the verified issues and applied fixes; it does not guarantee the absence of any future errors on all devices and Android versions.