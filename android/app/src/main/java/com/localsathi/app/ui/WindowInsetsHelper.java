package com.localsathi.app.ui;

import android.app.Activity;
import android.content.res.Configuration;
import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

public class WindowInsetsHelper {

    public static void setupEdgeToEdge(Activity activity) {
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);
        int nightMask = activity.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean isNight = nightMask == Configuration.UI_MODE_NIGHT_YES;
        WindowInsetsControllerCompat ctrl = WindowCompat.getInsetsController(
                activity.getWindow(), activity.getWindow().getDecorView());
        if (ctrl != null) {
            ctrl.setAppearanceLightStatusBars(!isNight);
            ctrl.setAppearanceLightNavigationBars(!isNight);
        }
    }

    public static void applyTopStatusBarPadding(View target) {
        final int padL = target.getPaddingLeft();
        final int padT = target.getPaddingTop();
        final int padR = target.getPaddingRight();
        final int padB = target.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(target, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.statusBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(padL + bars.left, padT + bars.top, padR + bars.right, padB);
            return insets;
        });
        ViewCompat.requestApplyInsets(target);
    }

    public static void applySystemBarPadding(View target) {
        final int padL = target.getPaddingLeft();
        final int padT = target.getPaddingTop();
        final int padR = target.getPaddingRight();
        final int padB = target.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(target, (v, insets) -> {
            Insets sys = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
                            | WindowInsetsCompat.Type.ime());
            v.setPadding(padL + sys.left, padT + sys.top, padR + sys.right, padB + sys.bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(target);
    }

    public static void applyBottomNavBarPadding(View bottomView) {
        final int padL = bottomView.getPaddingLeft();
        final int padT = bottomView.getPaddingTop();
        final int padR = bottomView.getPaddingRight();
        final int padB = bottomView.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(bottomView, (v, insets) -> {
            Insets nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            v.setPadding(padL, padT, padR, padB + nav.bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(bottomView);
    }
}
