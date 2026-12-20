package com.eds.smarttubef.common.misc;

import android.content.Context;
import android.os.Build;

import com.eds.smarttubef.api.android.AiDisclosure;
import com.eds.smarttubef.api.android.ClientType;
import com.eds.smarttubef.api.android.DeviceProfile;
import com.eds.smarttubef.api.android.InnerTubeClient;
import com.eds.smarttubef.api.android.PlayerInfo;
import com.eds.smarttubef.api.android.SmartTubeCore;
import com.eds.smarttubef.api.android.VisitorStore;
import com.eds.smarttubef.api.android.WebInfo;
import com.eds.smarttubef.common.prefs.ApiData;
import com.eds.smarttubef.common.utils.Utils;
import com.liskovsoft.sharedutils.locale.LocaleUtility;
import com.liskovsoft.sharedutils.mylogger.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Bridge between the SmartTubeF app and the new API core (SmartTubeCore).
 * Builds the core from the app settings, the device data and the app locale.
 */
public class ApiCoreManager {
    private static final String TAG = ApiCoreManager.class.getSimpleName();
    private static ApiCoreManager sInstance;
    private static final int AI_CACHE_LIMIT = 400;
    private final Context mContext;
    private final ApiData mApiData;
    private final Map<String, Boolean> mAiCache = Collections.synchronizedMap(
            new LinkedHashMap<String, Boolean>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
                    return size() > AI_CACHE_LIMIT;
                }
            });
    private final Map<String, List<AiCheckCallback>> mAiPending = new HashMap<>();
    private SmartTubeCore mCore;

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
            return description != null && description.length() > 0;
        }

        public boolean hasAiLabel() {
            return aiLabel != null && aiLabel.length() > 0;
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

    private ApiCoreManager(Context context) {
        mContext = context.getApplicationContext();
        mApiData = ApiData.instance(mContext);
        mApiData.setOnChange(this::reset);
    }

    public static ApiCoreManager instance(Context context) {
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

    public synchronized SmartTubeCore getCore() {
        if (mCore == null) {
            mCore = createCore();
        }
        return mCore;
    }

    /** Drops the cached core so the next call uses the current settings. */
    public synchronized void reset() {
        mCore = null;
        mAiCache.clear();
    }

    /** Cached AI flag for a video, or null when it was not checked yet. */
    public Boolean isAiVideoKnown(String videoId) {
        if (!isApiCoreEnabled() || !isShowAiLabelEnabled() || videoId == null) {
            return Boolean.FALSE;
        }
        return mAiCache.get(videoId);
    }

    /**
     * Checks in the background whether the video is marked as made with AI.
     * Results are cached in memory, so each video is checked once.
     */
    public void checkAiVideo(final String videoId, final AiCheckCallback callback) {
        if (!isApiCoreEnabled() || !isShowAiLabelEnabled() || videoId == null || videoId.length() == 0) {
            if (callback != null) {
                callback.onResult(false);
            }
            return;
        }
        Boolean known = mAiCache.get(videoId);
        if (known != null) {
            if (callback != null) {
                callback.onResult(known);
            }
            return;
        }
        synchronized (mAiPending) {
            List<AiCheckCallback> waiting = mAiPending.get(videoId);
            if (waiting != null) {
                if (callback != null) {
                    waiting.add(callback);
                }
                return;
            }
            waiting = new ArrayList<>();
            if (callback != null) {
                waiting.add(callback);
            }
            mAiPending.put(videoId, waiting);
        }
        new Thread(() -> {
            boolean isAi = false;
            try {
                WebInfo web = getCore().getWebInfo(videoId);
                isAi = web.hasAiBadge()
                        || (web.aiDisclosure != null && web.aiDisclosure.isMadeWithAi());
            } catch (Exception e) {
                Log.e(TAG, "AI check failed: " + videoId, e);
            }
            mAiCache.put(videoId, isAi);
            final boolean result = isAi;
            final List<AiCheckCallback> callbacks;
            synchronized (mAiPending) {
                callbacks = mAiPending.remove(videoId);
            }
            Utils.post(() -> {
                if (callbacks != null) {
                    for (AiCheckCallback cb : callbacks) {
                        if (cb != null) {
                            cb.onResult(result);
                        }
                    }
                }
            });
        }, "SmartTubeAiCheck").start();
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
        long cacheTtlMs = mApiData.isCacheEnabled() ? mApiData.getCacheTtlMinutes() * 60_000L : 0L;
        SmartTubeCore core = new SmartTubeCore(profile, language, country, visitorStore,
                mApiData.isPreferDirectUrlsEnabled(), cacheTtlMs);
        int timeoutMs = Math.max(5, mApiData.getTimeoutSeconds()) * 1_000;
        int attempts = Math.max(1, mApiData.getRetryCount());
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
        if (!isApiCoreEnabled() || videoId == null || videoId.length() == 0) {
            if (callback != null) {
                callback.onResult(null);
            }
            return;
        }
        new Thread(() -> {
            VideoExtras extras = null;
            try {
                SmartTubeCore core = getCore();
                String description = null;
                try {
                    PlayerInfo player = core.getPlayer(videoId, ClientType.ANDROID);
                    description = player.description;
                } catch (Exception e) {
                    Log.e(TAG, "Player extras failed: " + videoId, e);
                }
                String aiLabel = null;
                boolean aiBadge = false;
                if (isShowAiLabelEnabled()) {
                    try {
                        // One WEB request gives the disclosure and the web "AI" badge.
                        WebInfo web = core.getWebInfo(videoId);
                        aiLabel = buildAiLabel(web.aiDisclosure);
                        aiBadge = web.hasAiBadge();
                        if (aiLabel == null && aiBadge) {
                            aiLabel = mContext.getString(
                                    com.eds.smarttubef.common.R.string.api_video_ai_label);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Web AI info failed: " + videoId, e);
                    }
                }
                if (description != null || aiLabel != null) {
                    extras = new VideoExtras(description, aiLabel, aiBadge);
                }
            } catch (Exception e) {
                Log.e(TAG, "Video extras failed", e);
            }
            final VideoExtras result = extras;
            Utils.post(() -> {
                if (callback != null) {
                    callback.onResult(result);
                }
            });
        }, "SmartTubeApiExtras").start();
    }

    /** Runs a short API check in the background; the callback runs on the main thread. */
    public void testConnection(final TestCallback callback) {
        new Thread(() -> {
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
            Utils.post(() -> {
                if (callback != null) {
                    callback.onResult(result, detail);
                }
            });
        }, "SmartTubeApiTest").start();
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
}
