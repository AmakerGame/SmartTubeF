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
        mVisitorPrefs = context.getSharedPreferences(VISITOR_PREFS, Context.MODE_PRIVATE);
    }

    public static ApiData instance(Context context) {
        if (sInstance == null) {
            sInstance = new ApiData(context.getApplicationContext());
        }
        return sInstance;
    }

    /** Use SmartTubeCore for compatible features (video info, AI label, test). */
    public boolean isApiCoreEnabled() {
        return getBoolean(0, true);
    }

    public void setApiCoreEnabled(boolean enable) {
        setBoolean(0, enable);
    }

    /** Use IOS/ANDROID_VR fallback clients when ANDROID returns SABR only. */
    public boolean isPreferDirectUrlsEnabled() {
        return getBoolean(1, true);
    }

    public void setPreferDirectUrlsEnabled(boolean enable) {
        setBoolean(1, enable);
    }

    /** Show the "Made with AI" disclosure in video info. */
    public boolean isShowAiLabelEnabled() {
        return getBoolean(2, true);
    }

    public void setShowAiLabelEnabled(boolean enable) {
        setBoolean(2, enable);
    }

    /** Try youtubei.googleapis.com when www.youtube.com fails. */
    public boolean isHostFallbackEnabled() {
        return getBoolean(3, true);
    }

    public void setHostFallbackEnabled(boolean enable) {
        setBoolean(3, enable);
    }

    public boolean isCacheEnabled() {
        return getBoolean(4, true);
    }

    public void setCacheEnabled(boolean enable) {
        setBoolean(4, enable);
    }

    public int getCacheTtlMinutes() {
        return getInt(5, 5);
    }

    public void setCacheTtlMinutes(int minutes) {
        setInt(5, minutes);
    }

    public int getTimeoutSeconds() {
        return getInt(6, 20);
    }

    public void setTimeoutSeconds(int seconds) {
        setInt(6, seconds);
    }

    public int getRetryCount() {
        return getInt(7, 3);
    }

    public void setRetryCount(int count) {
        setInt(7, count);
    }

    /** Saved InnerTube visitorData token. */
    public String getVisitorId() {
        return mVisitorPrefs.getString(KEY_VISITOR_ID, null);
    }

    public void setVisitorId(String visitorId) {
        if (visitorId != null && visitorId.length() > 0) {
            mVisitorPrefs.edit().putString(KEY_VISITOR_ID, visitorId).apply();
        }
    }
}
