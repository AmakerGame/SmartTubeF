package com.eds.smarttubef.common.prefs;

import android.content.Context;
import android.content.SharedPreferences;

import com.eds.smarttubef.common.prefs.common.DataSaverBase;

/**
 * Settings and state of the SmartTubeF API core.
 * Stored in the same app preferences store as the other data classes.
 */
public class ApiData extends DataSaverBase {
    private static final String VISITOR_PREFS = "smarttubef_api";
    private static final String KEY_VISITOR_ID = "visitorData";
    private static ApiData sInstance;
    private final SharedPreferences mVisitorPrefs;

    private ApiData(Context context) {
        super(context, true);
        Context appContext = context.getApplicationContext();
        mVisitorPrefs = (appContext != null ? appContext : context)
                .getSharedPreferences(VISITOR_PREFS, Context.MODE_PRIVATE);
    }

    public static synchronized ApiData instance(Context context) {
        if (sInstance == null) {
            if (context == null) {
                throw new IllegalArgumentException("Context must not be null");
            }
            Context appContext = context.getApplicationContext();
            sInstance = new ApiData(appContext != null ? appContext : context);
        }
        return sInstance;
    }

    /** Use SmartTubeCore for compatible features (video info, AI label, test). */
    synchronized public boolean isApiCoreEnabled() {
        return getBoolean(0, true);
    }

    synchronized public void setApiCoreEnabled(boolean enable) {
        setBoolean(0, enable);
    }

    /** Use IOS/ANDROID_VR fallback clients when ANDROID returns SABR only. */
    synchronized public boolean isPreferDirectUrlsEnabled() {
        return getBoolean(1, true);
    }

    synchronized public void setPreferDirectUrlsEnabled(boolean enable) {
        setBoolean(1, enable);
    }

    /** Show the "Made with AI" disclosure in video info. */
    synchronized public boolean isShowAiLabelEnabled() {
        return getBoolean(2, true);
    }

    synchronized public void setShowAiLabelEnabled(boolean enable) {
        setBoolean(2, enable);
    }

    /** Try youtubei.googleapis.com when www.youtube.com fails. */
    synchronized public boolean isHostFallbackEnabled() {
        return getBoolean(3, true);
    }

    synchronized public void setHostFallbackEnabled(boolean enable) {
        setBoolean(3, enable);
    }

    synchronized public boolean isCacheEnabled() {
        return getBoolean(4, true);
    }

    synchronized public void setCacheEnabled(boolean enable) {
        setBoolean(4, enable);
    }

    synchronized public int getCacheTtlMinutes() {
        return clamp(getInt(5, 5), 1, 30);
    }

    synchronized public void setCacheTtlMinutes(int minutes) {
        setInt(5, clamp(minutes, 1, 30));
    }

    synchronized public int getTimeoutSeconds() {
        return clamp(getInt(6, 20), 10, 40);
    }

    synchronized public void setTimeoutSeconds(int seconds) {
        setInt(6, clamp(seconds, 10, 40));
    }

    synchronized public int getRetryCount() {
        return clamp(getInt(7, 3), 1, 5);
    }

    synchronized public void setRetryCount(int count) {
        setInt(7, clamp(count, 1, 5));
    }

    /** Saved InnerTube visitorData token. */
    public String getVisitorId() {
        String visitorId = mVisitorPrefs.getString(KEY_VISITOR_ID, null);
        return visitorId == null || visitorId.trim().isEmpty() ? null : visitorId;
    }

    public void setVisitorId(String visitorId) {
        if (visitorId == null || visitorId.trim().isEmpty()) {
            return;
        }
        mVisitorPrefs.edit().putString(KEY_VISITOR_ID, visitorId.trim()).apply();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
