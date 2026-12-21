package com.eds.smarttubef.common.misc;

import android.content.Context;
import android.os.Build;
import android.os.SystemClock;

import com.eds.smarttubef.api.android.AiDisclosure;
import com.eds.smarttubef.api.android.ClientType;
import com.eds.smarttubef.api.android.DeviceProfile;
import com.eds.smarttubef.api.android.InnerTubeClient;
import com.eds.smarttubef.api.android.PlayerInfo;
import com.eds.smarttubef.api.android.SmartTubeCore;
import com.eds.smarttubef.api.android.VisitorStore;
import com.eds.smarttubef.api.android.WebInfo;
import com.eds.smarttubef.common.prefs.ApiData;
import com.eds.smarttubef.common.prefs.GeneralData;
import com.eds.smarttubef.common.prefs.common.DataChangeBase;
import com.eds.smarttubef.common.utils.Utils;
import com.liskovsoft.sharedutils.locale.LocaleUtility;
import com.liskovsoft.sharedutils.mylogger.Log;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Bridge between the SmartTubeF app and the new API core (SmartTubeCore).
 * Builds the core from the app settings, the device data and the app locale.
 */
public class ApiCoreManager {
    private static final String TAG = ApiCoreManager.class.getSimpleName();
    private static final int AI_CACHE_LIMIT = 400;
    private static final int API_QUEUE_LIMIT = 64;
    private static ApiCoreManager sInstance;

    /**
     * Keep network work bounded. A saturated queue rejects new work rather than creating
     * unbounded threads or running blocking HTTP requests on the UI thread.
     */
    private static final ThreadPoolExecutor sApiExecutor = createApiExecutor();

    private final Context mContext;
    private final ApiData mApiData;
    private final Object mAiLock = new Object();
    private final LinkedHashMap<String, AiCacheEntry> mAiCache =
            new LinkedHashMap<String, AiCacheEntry>(64, 0.75f, true);
    private final Map<String, AiPendingRequest> mAiPending = new HashMap<>();
    private final DataChangeBase.OnDataChange mSettingsChangeListener = this::reset;

    private SmartTubeCore mCore;
    private long mSettingsGeneration;

    /** Video data from the new API that the old metadata may not have. */
    public static final class VideoExtras {
        public final String description;
        public final String aiLabel;
        public final boolean aiBadge;

        public VideoExtras(String description, String aiLabel, boolean aiBadge) {
            this.description = description;
            this.aiLabel = aiLabel;
            this.aiBadge = aiBadge;
        }

        public boolean hasDescription() {
            return description != null && !description.trim().isEmpty();
        }

        public boolean hasAiLabel() {
            return aiLabel != null && !aiLabel.trim().isEmpty();
        }
    }

    public interface VideoExtrasCallback {
        void onResult(VideoExtras extras);
    }

    public interface TestCallback {
        void onResult(boolean ok, String message);
    }

    public interface AiCheckCallback {
        void onResult(boolean isAi);
    }

    private static final class AiCacheEntry {
        final boolean isAi;
        final long createdAtElapsedMs;

        AiCacheEntry(boolean isAi, long createdAtElapsedMs) {
            this.isAi = isAi;
            this.createdAtElapsedMs = createdAtElapsedMs;
        }
    }

    private static final class AiPendingRequest {
        final List<AiCheckCallback> callbacks = new ArrayList<>();
    }

    private ApiCoreManager(Context context) {
        if (context == null) {
            throw new IllegalArgumentException("Context must not be null");
        }
        Context appContext = context.getApplicationContext();
        mContext = appContext != null ? appContext : context;
        mApiData = ApiData.instance(mContext);
        // DataChangeBase stores weak references: retain this callback strongly for the manager's lifetime.
        mApiData.setOnChange(mSettingsChangeListener);
    }

    public static synchronized ApiCoreManager instance(Context context) {
        if (sInstance == null) {
            sInstance = new ApiCoreManager(context);
        }
        return sInstance;
    }

    public boolean isApiCoreEnabled() {
        return mApiData.isApiCoreEnabled();
    }

    public boolean isShowAiLabelEnabled() {
        return mApiData.isShowAiLabelEnabled();
    }

    /** True when video extras (description and AI label) can be loaded with a network request. */
    public boolean isVideoExtrasEnabled() {
        return isApiCoreEnabled() && !isOptimizedPerformanceEnabled();
    }

    public synchronized SmartTubeCore getCore() {
        if (mCore == null) {
            mCore = createCore();
        }
        return mCore;
    }

    /** Drops the cached core and cached AI decisions so the next request uses current settings. */
    public void reset() {
        synchronized (this) {
            mCore = null;
        }

        List<AiCheckCallback> callbacks = new ArrayList<>();
        synchronized (mAiLock) {
            mSettingsGeneration++;
            mAiCache.clear();
            for (AiPendingRequest request : mAiPending.values()) {
                callbacks.addAll(request.callbacks);
            }
            mAiPending.clear();
        }
        dispatchAiCallbacks(callbacks, false);
    }

    /** Cached AI flag for a video, or null when it was not checked or has expired. */
    public Boolean isAiVideoKnown(String videoId) {
        if (!isAiBadgeCheckEnabled() || videoId == null || videoId.length() == 0) {
            return Boolean.FALSE;
        }
        synchronized (mAiLock) {
            return getCachedAiLocked(videoId);
        }
    }

    /**
     * Checks in the background whether the video is marked as made with AI.
     * Failed requests are not cached, so they can be retried when the card is focused again.
     */
    public void checkAiVideo(final String videoId, final AiCheckCallback callback) {
        if (!isAiBadgeCheckEnabled() || videoId == null || videoId.trim().isEmpty()) {
            dispatchAiCallback(callback, false);
            return;
        }

        final AiPendingRequest request;
        final Boolean cached;
        final long generation;
        synchronized (mAiLock) {
            generation = mSettingsGeneration;
            cached = getCachedAiLocked(videoId);
            if (cached != null) {
                request = null;
            } else {
                AiPendingRequest existing = mAiPending.get(videoId);
                if (existing != null) {
                    if (callback != null) {
                        existing.callbacks.add(callback);
                    }
                    return;
                }
                request = new AiPendingRequest();
                if (callback != null) {
                    request.callbacks.add(callback);
                }
                mAiPending.put(videoId, request);
            }
        }

        if (cached != null) {
            dispatchAiCallback(callback, cached, generation);
            return;
        }

        try {
            sApiExecutor.execute(() -> runAiCheck(videoId, request, generation));
        } catch (RejectedExecutionException e) {
            Log.e(TAG, "AI check queue is full: " + videoId, e);
            finishAiCheck(videoId, request, generation, false, false);
        }
    }

    private void runAiCheck(String videoId, AiPendingRequest request, long generation) {
        boolean success = false;
        boolean isAi = false;
        // A task can sit in the bounded queue while the user disables the API or
        // changes its settings. Do not start a now-obsolete network request.
        if (!isCurrentGeneration(generation) || !isAiBadgeCheckEnabled()) {
            finishAiCheck(videoId, request, generation, false, false);
            return;
        }
        try {
            WebInfo web = getCore().getWebInfo(videoId);
            if (web == null) {
                throw new IllegalStateException("WEB API returned no data");
            }
            isAi = web.hasAiBadge() || web.isMadeWithAi();
            success = true;
        } catch (Exception e) {
            Log.e(TAG, "AI check failed: " + videoId, e);
        }
        finishAiCheck(videoId, request, generation, success, isAi);
    }

    private void finishAiCheck(String videoId, AiPendingRequest request, long generation,
                               boolean success, boolean isAi) {
        List<AiCheckCallback> callbacks;
        synchronized (mAiLock) {
            // reset() may have invalidated this request and already notified its callbacks.
            if (mAiPending.get(videoId) != request) {
                return;
            }
            mAiPending.remove(videoId);
            callbacks = new ArrayList<>(request.callbacks);

            if (success && generation == mSettingsGeneration
                    && isAiBadgeCheckEnabled() && isAiCacheEnabled()) {
                long ttlMs = getAiCacheTtlMs();
                if (ttlMs > 0) {
                    mAiCache.put(videoId, new AiCacheEntry(isAi, SystemClock.elapsedRealtime()));
                    while (mAiCache.size() > AI_CACHE_LIMIT) {
                        Iterator<String> iterator = mAiCache.keySet().iterator();
                        if (!iterator.hasNext()) {
                            break;
                        }
                        iterator.next();
                        iterator.remove();
                    }
                }
            }
        }
        // Preserve the existing callback contract: false means "not confirmed as AI".
        // A failed network request is nevertheless not stored in the cache.
        dispatchAiCallbacks(callbacks, success && isAi, generation);
    }

    private Boolean getCachedAiLocked(String videoId) {
        if (!isAiCacheEnabled()) {
            mAiCache.clear();
            return null;
        }
        long ttlMs = getAiCacheTtlMs();
        if (ttlMs <= 0) {
            mAiCache.clear();
            return null;
        }
        AiCacheEntry entry = mAiCache.get(videoId);
        if (entry == null) {
            return null;
        }
        if (SystemClock.elapsedRealtime() - entry.createdAtElapsedMs >= ttlMs) {
            mAiCache.remove(videoId);
            return null;
        }
        return entry.isAi;
    }

    private boolean isOptimizedPerformanceEnabled() {
        try {
            return GeneralData.instance(mContext).isOptimizedPerformanceEnabled();
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isAiBadgeCheckEnabled() {
        // The API setting controls disclosure text in video info only. It must not
        // disable the separate compact AI badge option on browse cards.
        // In optimized mode skip per-card AI checks to reduce network requests.
        if (isOptimizedPerformanceEnabled()) {
            return false;
        }
        return mApiData.isApiCoreEnabled();
    }

    private boolean isAiCacheEnabled() {
        return mApiData.isCacheEnabled();
    }

    private long getAiCacheTtlMs() {
        return mApiData.getCacheTtlMinutes() * 60_000L;
    }

    private long getSettingsGeneration() {
        synchronized (mAiLock) {
            return mSettingsGeneration;
        }
    }

    private SmartTubeCore createCore() {
        Locale locale = LocaleUtility.getCurrentLocale(mContext);
        String language = locale != null && locale.getLanguage().length() > 0 ? locale.getLanguage() : "en";
        String country = locale != null && locale.getCountry().length() > 0 ? locale.getCountry() : "US";
        DeviceProfile profile = new DeviceProfile(
                Build.VERSION.RELEASE != null ? Build.VERSION.RELEASE : "11",
                String.valueOf(Build.VERSION.SDK_INT),
                Build.MODEL != null ? Build.MODEL : "Android TV",
                Build.MANUFACTURER != null ? Build.MANUFACTURER : "Android",
                Build.ID != null ? Build.ID : "unknown");
        VisitorStore visitorStore = new VisitorStore() {
            @Override
            public String load() {
                return mApiData.getVisitorId();
            }

            @Override
            public void save(String visitorData) {
                mApiData.setVisitorId(visitorData);
            }
        };
        long cacheTtlMs = mApiData.isCacheEnabled() ? getAiCacheTtlMs() : 0L;
        SmartTubeCore core = new SmartTubeCore(profile, language, country, visitorStore,
                mApiData.isPreferDirectUrlsEnabled(), cacheTtlMs);
        int timeoutMs = mApiData.getTimeoutSeconds() * 1_000;
        int attempts = mApiData.getRetryCount();
        if (isOptimizedPerformanceEnabled()) {
            timeoutMs = Math.min(timeoutMs, 5_000);
            attempts = 1;
        }
        for (ClientType type : ClientType.values()) {
            InnerTubeClient client = core.getClient(type);
            client.setTimeoutMs(timeoutMs);
            client.setMaxAttempts(attempts);
            client.setHostFallbackEnabled(mApiData.isHostFallbackEnabled());
        }
        return core;
    }

    /** Loads the description and the AI label in the background; the callback runs on the main thread. */
    public void loadVideoExtras(final String videoId, final VideoExtrasCallback callback) {
        if (callback == null) {
            return;
        }
        // In optimized mode skip description/AI network requests for faster loading.
        if (isOptimizedPerformanceEnabled()) {
            dispatchVideoExtras(callback, null);
            return;
        }
        if (!isApiCoreEnabled() || videoId == null || videoId.trim().isEmpty()) {
            dispatchVideoExtras(callback, null);
            return;
        }

        final long generation = getSettingsGeneration();
        try {
            sApiExecutor.execute(() -> {
                VideoExtras extras = null;
                try {
                    SmartTubeCore core = getCore();
                    String description = null;
                    try {
                        PlayerInfo player = core.getPlayer(videoId, ClientType.ANDROID);
                        description = player != null ? player.description : null;
                    } catch (Exception e) {
                        Log.e(TAG, "Player extras failed: " + videoId, e);
                    }

                    String aiLabel = null;
                    boolean aiBadge = false;
                    if (isShowAiLabelEnabled()) {
                        try {
                            // One WEB request gives the disclosure and the web "AI" badge.
                            WebInfo web = core.getWebInfo(videoId);
                            if (web != null) {
                                aiLabel = buildAiLabel(web.aiDisclosure);
                                aiBadge = web.hasAiBadge();
                                if (aiLabel == null && aiBadge) {
                                    aiLabel = mContext.getString(
                                            com.eds.smarttubef.common.R.string.api_video_ai_label);
                                }
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Web AI info failed: " + videoId, e);
                        }
                    }
                    if (description != null || aiLabel != null) {
                        extras = new VideoExtras(description, aiLabel, aiBadge);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Video extras failed: " + videoId, e);
                }

                dispatchVideoExtras(callback, extras, generation);
            });
        } catch (RejectedExecutionException e) {
            Log.e(TAG, "Video extras queue is full: " + videoId, e);
            dispatchVideoExtras(callback, null, generation);
        }
    }

    /** Runs a short API check in the background; the callback runs on the main thread. */
    public void testConnection(final TestCallback callback) {
        if (callback == null) {
            return;
        }
        final long generation = getSettingsGeneration();
        try {
            sApiExecutor.execute(() -> {
                boolean ok = false;
                String message;
                try {
                    SmartTubeCore core = getCore();
                    core.clearCache();
                    String visitor = core.getAndroidClient().refreshVisitorId();
                    ok = visitor != null && visitor.length() > 0;
                    message = ok ? "visitorData OK" : "empty visitorData";
                } catch (Exception e) {
                    message = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                }
                final boolean result = ok;
                final String detail = message;
                dispatchTestResult(callback, result, detail, generation);
            });
        } catch (RejectedExecutionException e) {
            Log.e(TAG, "API test queue is full", e);
            dispatchTestResult(callback, false, "API task queue is full");
        }
    }

    private boolean isCurrentGeneration(long generation) {
        synchronized (mAiLock) {
            return generation == mSettingsGeneration;
        }
    }

    private void dispatchAiCallback(AiCheckCallback callback, boolean isAi, long generation) {
        if (callback == null) {
            return;
        }
        Utils.post(() -> {
            try {
                callback.onResult(isAi && isCurrentGeneration(generation) && isAiBadgeCheckEnabled());
            } catch (Exception e) {
                Log.e(TAG, "AI callback failed", e);
            }
        });
    }

    private void dispatchAiCallback(AiCheckCallback callback, boolean isAi) {
        if (callback == null) {
            return;
        }
        Utils.post(() -> {
            try {
                callback.onResult(isAi);
            } catch (Exception e) {
                Log.e(TAG, "AI callback failed", e);
            }
        });
    }

    private void dispatchAiCallbacks(List<AiCheckCallback> callbacks, boolean isAi) {
        if (callbacks == null || callbacks.isEmpty()) {
            return;
        }
        Utils.post(() -> {
            for (AiCheckCallback callback : callbacks) {
                if (callback == null) {
                    continue;
                }
                try {
                    callback.onResult(isAi);
                } catch (Exception e) {
                    Log.e(TAG, "AI callback failed", e);
                }
            }
        });
    }

    private void dispatchAiCallbacks(List<AiCheckCallback> callbacks, boolean isAi, long generation) {
        if (callbacks == null || callbacks.isEmpty()) {
            return;
        }
        Utils.post(() -> {
            boolean current = isCurrentGeneration(generation) && isAiBadgeCheckEnabled();
            for (AiCheckCallback callback : callbacks) {
                if (callback == null) {
                    continue;
                }
                try {
                    callback.onResult(isAi && current);
                } catch (Exception e) {
                    Log.e(TAG, "AI callback failed", e);
                }
            }
        });
    }

    private void dispatchVideoExtras(VideoExtrasCallback callback, VideoExtras extras) {
        dispatchVideoExtras(callback, extras, getSettingsGeneration());
    }

    private void dispatchVideoExtras(VideoExtrasCallback callback, VideoExtras extras, long generation) {
        Utils.post(() -> {
            try {
                // Check on the main thread as well: settings may change after the worker
                // finishes but before its callback is delivered.
                callback.onResult(isCurrentGeneration(generation) && isApiCoreEnabled() ? extras : null);
            } catch (Exception e) {
                Log.e(TAG, "Video extras callback failed", e);
            }
        });
    }

    private void dispatchTestResult(TestCallback callback, boolean ok, String message) {
        Utils.post(() -> {
            try {
                callback.onResult(ok, message);
            } catch (Exception e) {
                Log.e(TAG, "API test callback failed", e);
            }
        });
    }

    private void dispatchTestResult(TestCallback callback, boolean ok, String message, long generation) {
        Utils.post(() -> {
            try {
                if (isCurrentGeneration(generation)) {
                    callback.onResult(ok, message);
                } else {
                    callback.onResult(false, "Settings changed while the API test was running");
                }
            } catch (Exception e) {
                Log.e(TAG, "API test callback failed", e);
            }
        });
    }

    private String buildAiLabel(AiDisclosure disclosure) {
        if (disclosure == null || !disclosure.isMadeWithAi()) {
            return null;
        }
        StringBuilder builder = new StringBuilder();
        if (disclosure.header != null && disclosure.header.length() > 0) {
            builder.append(disclosure.header);
        } else {
            builder.append(mContext.getString(com.eds.smarttubef.common.R.string.api_video_ai_label));
        }
        if (disclosure.bodyText != null && disclosure.bodyText.length() > 0) {
            builder.append("\n").append(disclosure.bodyText);
        }
        if (disclosure.learnMoreUrl != null && disclosure.learnMoreUrl.length() > 0) {
            builder.append("\n").append(disclosure.learnMoreUrl);
        }
        return builder.toString();
    }

    private static ThreadPoolExecutor createApiExecutor() {
        AtomicInteger threadNumber = new AtomicInteger(1);
        ThreadFactory threadFactory = runnable -> {
            Thread thread = new Thread(runnable, "SmartTubeApi-" + threadNumber.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        };
        return new ThreadPoolExecutor(
                2,
                3,
                30L,
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(API_QUEUE_LIMIT),
                threadFactory,
                new ThreadPoolExecutor.AbortPolicy());
    }
}
