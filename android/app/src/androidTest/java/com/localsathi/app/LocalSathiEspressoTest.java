package com.localsathi.app;

import android.content.Context;
import android.content.res.Resources;
import android.view.Menu;
import android.view.View;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.espresso.Espresso;
import androidx.test.espresso.NoMatchingViewException;
import androidx.test.espresso.ViewAssertion;
import androidx.test.espresso.intent.Intents;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.localsathi.app.data.SessionManager;
import com.localsathi.app.ui.ExpenseEstimatorActivity;
import com.localsathi.app.ui.FeedbackActivity;
import com.localsathi.app.ui.ContactActivity;
import com.localsathi.app.ui.LoginActivity;
import com.localsathi.app.ui.MainActivity;
import com.localsathi.app.ui.PreviousTripsActivity;
import com.localsathi.app.ui.ProfileActivity;
import com.localsathi.app.ui.SettingsActivity;
import com.localsathi.app.ui.SuggestionsActivity;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.intent.Intents.intended;
import static androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.containsString;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class LocalSathiEspressoTest {

    @Before
    public void setUp() {
        Intents.init();
        Context ctx = ApplicationProvider.getApplicationContext();
        SessionManager sm = new SessionManager(ctx);
        sm.setLanguageCode("en");
        sm.setThemeMode(SessionManager.THEME_DARK);
    }

    @After
    public void tearDown() {
        Intents.release();
    }

    private static ViewAssertion hasMinTouchTarget48dp() {
        return (view, noViewFoundException) -> {
            if (noViewFoundException != null) throw noViewFoundException;
            float density = view.getResources().getDisplayMetrics().density;
            int minPx = Math.round(48f * density);
            assertTrue("Width too small: " + view.getWidth() + " < " + minPx, view.getWidth() >= minPx - 1);
            assertTrue("Height too small: " + view.getHeight() + " < " + minPx, view.getHeight() >= minPx - 1);
        };
    }

    @Test
    public void bottomNavHasExactlyFourItemsAndNoSos() {
        try (ActivityScenario<MainActivity> sc = ActivityScenario.launch(MainActivity.class)) {
            sc.onActivity(act -> {
                BottomNavigationView nav = act.findViewById(R.id.bottomNav);
                Menu menu = nav.getMenu();
                assertEquals(4, menu.size());
                Resources res = act.getResources();
                int sosId = res.getIdentifier("nav_sos", "id", act.getPackageName());
                assertEquals(0, sosId);
            });
            onView(withId(R.id.etHomeQuickSearch)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void topBarSosOpensAndReturnsToEachOfFourTabsWithoutStacking() {
        try (ActivityScenario<MainActivity> sc = ActivityScenario.launch(MainActivity.class)) {
            int[] tabIds = {R.id.nav_home, R.id.nav_nearby, R.id.nav_plan, R.id.nav_guide};
            int[] verifyIds = {R.id.etHomeQuickSearch, R.id.etNearbySearch, R.id.etPlanFrom, R.id.etGuideSearch};

            for (int i = 0; i < tabIds.length; i++) {
                onView(withId(tabIds[i])).perform(click());
                onView(withId(verifyIds[i])).check(matches(isDisplayed()));
                onView(withId(R.id.btnTopSos)).check(matches(isDisplayed())).check(hasMinTouchTarget48dp());

                // Tap SOS twice -> second tap must be ignored (no duplicate stacked SOS)
                onView(withId(R.id.btnTopSos)).perform(click());
                onView(withId(R.id.btnCall112)).check(matches(isDisplayed()));
                onView(withId(R.id.btnTopSos)).perform(click());

                // Single back returns to exact tab we came from
                Espresso.pressBack();
                onView(withId(verifyIds[i])).check(matches(isDisplayed()));
            }
        }
    }

    @Test
    public void homeSosButtonDisplaysEmergencyControlsAndNearbyDeepLinkWorks() {
        try (ActivityScenario<MainActivity> sc = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.btnHomeSos)).perform(scrollTo(), click());
            onView(withId(R.id.btnShareWhatsappSos)).check(matches(isDisplayed()));
            onView(withId(R.id.llEmergencyDials)).check(matches(isDisplayed()));
            onView(withId(R.id.btnNearPolice)).check(matches(isDisplayed()));
            onView(withId(R.id.btnNearHospital)).check(matches(isDisplayed()));
            onView(withId(R.id.btnNearStation)).check(matches(isDisplayed()));

            // Nearby ?q= helpline auto-search deep link
            onView(withId(R.id.btnNearPolice)).perform(click());
            onView(withId(R.id.etNearbySearch)).check(matches(withText(containsString("police"))));
        }
    }

    @Test
    public void backFromNearbyReturnsHomeAndBackFromHomeExits() {
        try (ActivityScenario<MainActivity> sc = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.nav_nearby)).perform(click());
            onView(withId(R.id.etNearbySearch)).check(matches(isDisplayed()));
            Espresso.pressBack();
            onView(withId(R.id.etHomeQuickSearch)).check(matches(isDisplayed()));

            sc.onActivity(act -> {
                act.getOnBackPressedDispatcher().onBackPressed();
                assertTrue(act.isFinishing());
            });
        }
    }

    @Test
    public void homeSearchPrefillsPlanJourneyAndShortcutsWork() {
        try (ActivityScenario<MainActivity> sc = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.etHomeQuickSearch)).perform(replaceText("Marine Drive"), closeSoftKeyboard());
            onView(withId(R.id.btnHomePlanRoute)).perform(click());
            onView(withId(R.id.etPlanTo)).check(matches(withText(containsString("Marine Drive"))));

            onView(withId(R.id.btnTopSettings)).perform(click());
            intended(hasComponent(SettingsActivity.class.getName()));
            Espresso.pressBack();

            onView(withId(R.id.btnTopProfile)).perform(click());
            intended(hasComponent(ProfileActivity.class.getName()));
            Espresso.pressBack();

            onView(withId(R.id.cardHomeSuggestions)).perform(scrollTo(), click());
            intended(hasComponent(SuggestionsActivity.class.getName()));
            Espresso.pressBack();

            onView(withId(R.id.cardHomeBudget)).perform(scrollTo(), click());
            intended(hasComponent(ExpenseEstimatorActivity.class.getName()));
            Espresso.pressBack();

            onView(withId(R.id.cardHomeTrips)).perform(scrollTo(), click());
            intended(hasComponent(PreviousTripsActivity.class.getName()));
        }
    }

    @Test
    public void settingsEntriesOpenScreensAndLanguageSwitchWorks() {
        try (ActivityScenario<SettingsActivity> sc = ActivityScenario.launch(SettingsActivity.class)) {
            onView(withId(R.id.btnSettingsTrips)).perform(scrollTo(), click());
            intended(hasComponent(PreviousTripsActivity.class.getName()));
            Espresso.pressBack();

            onView(withId(R.id.btnSettingsExpense)).perform(scrollTo(), click());
            intended(hasComponent(ExpenseEstimatorActivity.class.getName()));
            Espresso.pressBack();

            onView(withId(R.id.btnSettingsFeedback)).perform(scrollTo(), click());
            intended(hasComponent(FeedbackActivity.class.getName()));
            Espresso.pressBack();

            onView(withId(R.id.btnSettingsContact)).perform(scrollTo(), click());
            intended(hasComponent(ContactActivity.class.getName()));
            Espresso.pressBack();

            onView(withId(R.id.rowAppLanguage)).perform(scrollTo(), click());
            onView(withText(containsString("Hindi"))).perform(click());
            // Reset back to English cleanly
            Context ctx = ApplicationProvider.getApplicationContext();
            new SessionManager(ctx).setLanguageCode("en");
        }
    }

    @Test
    public void loginGuestContinueLaunchesMain() {
        try (ActivityScenario<LoginActivity> sc = ActivityScenario.launch(LoginActivity.class)) {
            onView(withId(R.id.tvContinueGuest)).perform(scrollTo(), click());
            intended(hasComponent(MainActivity.class.getName()));
        }
    }
}
