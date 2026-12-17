package com.localsathi.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.localsathi.app.R;
import com.localsathi.app.data.SessionManager;

public class MainActivity extends AppCompatActivity {

    private static final String TAG_HOME = "TAB_HOME";
    private static final String TAG_NEARBY = "TAB_NEARBY";
    private static final String TAG_PLAN = "TAB_PLAN";
    private static final String TAG_GUIDE = "TAB_GUIDE";
    private static final String TAG_SOS = "SCREEN_SOS";
    private static final String STATE_ACTIVE_TAB = "active_tab_id";

    private BottomNavigationView bottomNav;
    private ExtendedFloatingActionButton fabAiBot;
    private TextView btnTopProfile;
    private int currentTabId = R.id.nav_home;
    private boolean programmaticNavSelect = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);

        SessionManager session = new SessionManager(this);
        session.applySavedThemeMode();
        if (!"en".equals(session.getLanguageCode())) {
            session.applySavedLocaleOnly();
        }

        super.onCreate(savedInstanceState);
        WindowInsetsHelper.setupEdgeToEdge(this);

        setContentView(R.layout.activity_main);

        View topBar = findViewById(R.id.topBarContainer);
        WindowInsetsHelper.applyTopStatusBarPadding(topBar);

        TextView tvTitle = findViewById(R.id.tvTopTitle);
        formatBrandTitle(tvTitle);

        bottomNav = findViewById(R.id.bottomNav);
        WindowInsetsHelper.applyBottomNavBarPadding(bottomNav);

        fabAiBot = findViewById(R.id.fabAiBot);
        final int baseFabBottom = ((ViewGroup.MarginLayoutParams) fabAiBot.getLayoutParams()).bottomMargin;
        ViewCompat.setOnApplyWindowInsetsListener(fabAiBot, (v, insets) -> {
            Insets nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            lp.bottomMargin = baseFabBottom + nav.bottom;
            v.setLayoutParams(lp);
            return insets;
        });

        btnTopProfile = findViewById(R.id.btnTopProfile);
        refreshProfileBadge();

        ImageButton btnTopSos = findViewById(R.id.btnTopSos);
        btnTopSos.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            v.animate().scaleX(0.90f).scaleY(0.90f).setDuration(80).withEndAction(() ->
                    v.animate().scaleX(1f).scaleY(1f).setDuration(110).start()).start();
            openSosScreen();
        });

        btnTopProfile.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        findViewById(R.id.btnTopSettings).setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        fabAiBot.setOnClickListener(v ->
                new LocalBotSheetFragment().show(getSupportFragmentManager(), "LocalBot"));

        bottomNav.setOnItemSelectedListener(item -> {
            if (programmaticNavSelect) return true;
            closeSosIfOpen();
            int id = item.getItemId();
            if (id == R.id.nav_home) showTab(R.id.nav_home);
            else if (id == R.id.nav_nearby) showTab(R.id.nav_nearby);
            else if (id == R.id.nav_plan) showTab(R.id.nav_plan);
            else if (id == R.id.nav_guide) showTab(R.id.nav_guide);
            return true;
        });

        getSupportFragmentManager().addOnBackStackChangedListener(this::syncChromeWithSosState);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (isSosOpen()) {
                    getSupportFragmentManager().popBackStack(TAG_SOS, FragmentManager.POP_BACK_STACK_INCLUSIVE);
                } else if (currentTabId != R.id.nav_home) {
                    switchTab(R.id.nav_home);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        if (savedInstanceState == null) {
            handleIncomingIntent(getIntent());
        } else {
            currentTabId = savedInstanceState.getInt(STATE_ACTIVE_TAB, R.id.nav_home);
            selectNavItemSilently(currentTabId);
            syncChromeWithSosState();
        }
    }

    private void formatBrandTitle(TextView tv) {
        String appName = getString(R.string.app_name);
        int idx = appName.indexOf("Sathi");
        if (idx > 0) {
            SpannableStringBuilder ssb = new SpannableStringBuilder(appName);
            ssb.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.brand_title_prefix)),
                    0, idx, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            ssb.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.brand_gold)),
                    idx, appName.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            tv.setText(ssb);
        } else {
            tv.setText(appName);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_ACTIVE_TAB, currentTabId);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshProfileBadge();
    }

    private void refreshProfileBadge() {
        if (btnTopProfile == null) return;
        String name = new SessionManager(this).getUserName();
        String initial = (name != null && !name.trim().isEmpty())
                ? String.valueOf(Character.toUpperCase(name.trim().charAt(0)))
                : "E";
        btnTopProfile.setText(initial);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingIntent(intent);
    }

    private void handleIncomingIntent(Intent intent) {
        if (intent != null && "plan".equals(intent.getStringExtra("open_tab"))) {
            String from = intent.getStringExtra("from_query");
            String to = intent.getStringExtra("to_query");
            openPlanWithArgs(from, null, null, to, null, null);
        } else {
            switchTab(R.id.nav_home);
        }
    }

    private String tagForTab(int menuItemId) {
        if (menuItemId == R.id.nav_nearby) return TAG_NEARBY;
        if (menuItemId == R.id.nav_plan) return TAG_PLAN;
        if (menuItemId == R.id.nav_guide) return TAG_GUIDE;
        return TAG_HOME;
    }

    private Fragment createFragmentForTab(int menuItemId) {
        if (menuItemId == R.id.nav_nearby) return new NearbyFragment();
        if (menuItemId == R.id.nav_plan) return new PlanJourneyFragment();
        if (menuItemId == R.id.nav_guide) return new CityGuideFragment();
        return new HomeFragment();
    }

    private void showTab(int menuItemId) {
        currentTabId = menuItemId;
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction ft = fm.beginTransaction();
        String targetTag = tagForTab(menuItemId);

        String[] tags = {TAG_HOME, TAG_NEARBY, TAG_PLAN, TAG_GUIDE};
        for (String tag : tags) {
            Fragment existing = fm.findFragmentByTag(tag);
            if (existing != null && !tag.equals(targetTag)) {
                ft.hide(existing);
            }
        }

        Fragment target = fm.findFragmentByTag(targetTag);
        if (target == null) {
            target = createFragmentForTab(menuItemId);
            ft.add(R.id.fragmentContainer, target, targetTag);
        } else {
            ft.show(target);
        }
        ft.commitAllowingStateLoss();
        fabAiBot.extend();
    }

    private void selectNavItemSilently(int menuItemId) {
        programmaticNavSelect = true;
        bottomNav.setSelectedItemId(menuItemId);
        programmaticNavSelect = false;
    }

    public boolean isSosOpen() {
        return getSupportFragmentManager().findFragmentByTag(TAG_SOS) != null;
    }

    public void openSosScreen() {
        if (isSosOpen()) return;
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction ft = fm.beginTransaction();
        ft.setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out,
                android.R.anim.fade_in, android.R.anim.fade_out);
        ft.add(R.id.fragmentContainer, new HelplineFragment(), TAG_SOS);
        ft.addToBackStack(TAG_SOS);
        ft.commitAllowingStateLoss();
        bottomNav.setVisibility(View.GONE);
        fabAiBot.hide();
    }

    public void closeSosIfOpen() {
        if (isSosOpen()) {
            getSupportFragmentManager().popBackStackImmediate(TAG_SOS, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        }
        syncChromeWithSosState();
    }

    private void syncChromeWithSosState() {
        boolean sos = isSosOpen();
        bottomNav.setVisibility(sos ? View.GONE : View.VISIBLE);
        if (sos) fabAiBot.hide();
        else fabAiBot.show();
    }

    public void setFabExtended(boolean extended) {
        if (fabAiBot == null || isSosOpen()) return;
        if (extended && !fabAiBot.isExtended()) fabAiBot.extend();
        else if (!extended && fabAiBot.isExtended()) fabAiBot.shrink();
    }

    public void switchTab(int menuItemId) {
        closeSosIfOpen();
        selectNavItemSilently(menuItemId);
        showTab(menuItemId);
    }

    public void openPlanWithArgs(String fromQuery, Double fromLat, Double fromLng,
                                 String toQuery, Double toLat, Double toLng) {
        closeSosIfOpen();
        Bundle b = new Bundle();
        if (fromQuery != null) b.putString("from_query", fromQuery);
        if (fromLat != null && fromLng != null) {
            b.putDouble("from_lat", fromLat);
            b.putDouble("from_lng", fromLng);
        }
        if (toQuery != null) b.putString("to_query", toQuery);
        if (toLat != null && toLng != null) {
            b.putDouble("to_lat", toLat);
            b.putDouble("to_lng", toLng);
        }

        currentTabId = R.id.nav_plan;
        selectNavItemSilently(R.id.nav_plan);

        FragmentManager fm = getSupportFragmentManager();
        Fragment existing = fm.findFragmentByTag(TAG_PLAN);
        if (existing instanceof PlanJourneyFragment) {
            showTab(R.id.nav_plan);
            ((PlanJourneyFragment) existing).applyExternalArguments(b);
        } else {
            PlanJourneyFragment frag = new PlanJourneyFragment();
            frag.setArguments(b);
            FragmentTransaction ft = fm.beginTransaction();
            String[] tags = {TAG_HOME, TAG_NEARBY, TAG_GUIDE};
            for (String t : tags) {
                Fragment other = fm.findFragmentByTag(t);
                if (other != null) ft.hide(other);
            }
            ft.add(R.id.fragmentContainer, frag, TAG_PLAN);
            ft.commitAllowingStateLoss();
        }
    }

    public void openNearbyWithQuery(String query) {
        closeSosIfOpen();
        Bundle b = new Bundle();
        b.putString("search_query", query);

        currentTabId = R.id.nav_nearby;
        selectNavItemSilently(R.id.nav_nearby);

        FragmentManager fm = getSupportFragmentManager();
        Fragment existing = fm.findFragmentByTag(TAG_NEARBY);
        if (existing instanceof NearbyFragment) {
            showTab(R.id.nav_nearby);
            ((NearbyFragment) existing).applyExternalQuery(query);
        } else {
            NearbyFragment frag = new NearbyFragment();
            frag.setArguments(b);
            FragmentTransaction ft = fm.beginTransaction();
            String[] tags = {TAG_HOME, TAG_PLAN, TAG_GUIDE};
            for (String t : tags) {
                Fragment other = fm.findFragmentByTag(t);
                if (other != null) ft.hide(other);
            }
            ft.add(R.id.fragmentContainer, frag, TAG_NEARBY);
            ft.commitAllowingStateLoss();
        }
    }

    public void openGuideWithQuery(String query) {
        closeSosIfOpen();
        Bundle b = new Bundle();
        b.putString("search_query", query);

        currentTabId = R.id.nav_guide;
        selectNavItemSilently(R.id.nav_guide);

        FragmentManager fm = getSupportFragmentManager();
        Fragment existing = fm.findFragmentByTag(TAG_GUIDE);
        if (existing instanceof CityGuideFragment) {
            showTab(R.id.nav_guide);
            ((CityGuideFragment) existing).applyExternalQuery(query);
        } else {
            CityGuideFragment frag = new CityGuideFragment();
            frag.setArguments(b);
            FragmentTransaction ft = fm.beginTransaction();
            String[] tags = {TAG_HOME, TAG_NEARBY, TAG_PLAN};
            for (String t : tags) {
                Fragment other = fm.findFragmentByTag(t);
                if (other != null) ft.hide(other);
            }
            ft.add(R.id.fragmentContainer, frag, TAG_GUIDE);
            ft.commitAllowingStateLoss();
        }
    }
}
