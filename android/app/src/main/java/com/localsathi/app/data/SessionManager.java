package com.localsathi.app.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import com.localsathi.app.model.User;

public class SessionManager {
    private static final String PREF_NAME = "localsathi_prefs";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String KEY_USER_GENDER = "user_gender";
    private static final String KEY_LANGUAGE = "app_language";
    private static final String KEY_BUDGET_MODE = "budget_mode";
    private static final String KEY_THEME_MODE = "app_theme_mode";

    public static final int THEME_DARK = 0;
    public static final int THEME_LIGHT = 1;
    public static final int THEME_SYSTEM = 2;

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveUserSession(User user) {
        prefs.edit()
                .putLong(KEY_USER_ID, user.id)
                .putString(KEY_USER_NAME, user.name)
                .putString(KEY_USER_EMAIL, user.email)
                .putString(KEY_USER_GENDER, user.gender != null ? user.gender : "other")
                .apply();
    }

    public void logout() {
        prefs.edit()
                .remove(KEY_USER_ID)
                .remove(KEY_USER_NAME)
                .remove(KEY_USER_EMAIL)
                .remove(KEY_USER_GENDER)
                .apply();
    }

    public boolean isLoggedIn() {
        return prefs.getLong(KEY_USER_ID, 0L) > 0L;
    }

    /** Returns logged-in userId, or 0 for guest mode (all local SQLite features still work!). */
    public long getActiveUserId() {
        return prefs.getLong(KEY_USER_ID, 0L);
    }

    public String getUserName() {
        return prefs.getString(KEY_USER_NAME, "Explorer");
    }

    public String getUserGreetingPrefix() {
        String g = prefs.getString(KEY_USER_GENDER, "other").toLowerCase();
        if ("male".equals(g)) return "Mr. ";
        if ("female".equals(g)) return "Ms. ";
        return "";
    }

    public void setBudgetMode(String mode) {
        prefs.edit().putString(KEY_BUDGET_MODE, mode).apply();
    }

    public String getBudgetMode() {
        return prefs.getString(KEY_BUDGET_MODE, "comfort");
    }

    public void setLanguageCode(String code) {
        prefs.edit().putString(KEY_LANGUAGE, code).apply();
        applySavedLocaleOnly();
    }

    public void applySavedLocaleOnly() {
        String code = getLanguageCode();
        LocaleListCompat locales = LocaleListCompat.forLanguageTags(code);
        AppCompatDelegate.setApplicationLocales(locales);
    }

    public String getLanguageCode() {
        return prefs.getString(KEY_LANGUAGE, "en");
    }

    public void setThemeMode(int mode) {
        prefs.edit().putInt(KEY_THEME_MODE, mode).apply();
        applySavedThemeMode();
    }

    public int getThemeMode() {
        return prefs.getInt(KEY_THEME_MODE, THEME_DARK);
    }

    public void applySavedThemeMode() {
        int m = getThemeMode();
        if (m == THEME_LIGHT) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else if (m == THEME_SYSTEM) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        }
    }
}
