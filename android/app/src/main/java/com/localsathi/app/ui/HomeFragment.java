package com.localsathi.app.ui;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.localsathi.app.R;
import com.localsathi.app.data.LocalSathiDbHelper;
import com.localsathi.app.data.SessionManager;
import com.localsathi.app.model.FeedbackItem;
import com.localsathi.app.service.GoogleMapsRestClient;
import com.localsathi.app.service.MumbaiTransitEngine;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Objects;

public class HomeFragment extends Fragment {

    private TextView tvPulseTemp, tvPulseWeather, tvPulseVibe, tvPulseRail;
    private View llPulseSkeleton, llPulseRows, llPulseOffline, vPulseLiveDot;
    private ObjectAnimator pulseAnimator, skeletonAnimator;
    private RecyclerView rvSlider;
    private LinearLayout llDots;
    private FeedbackSliderAdapter sliderAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);

        SessionManager session = new SessionManager(requireContext());
        TextView tvWelcome = v.findViewById(R.id.tvHomeWelcome);
        tvWelcome.setText(getString(R.string.welcome) + " " + session.getUserGreetingPrefix() + session.getUserName());

        EditText etSearch = v.findViewById(R.id.etHomeQuickSearch);
        View btnPlan = v.findViewById(R.id.btnHomePlanRoute);
        View btnExplore = v.findViewById(R.id.btnHomeExploreGuide);
        ChipGroup chipGroup = v.findViewById(R.id.llHomeChips);

        tvPulseTemp = v.findViewById(R.id.tvPulseTemp);
        tvPulseWeather = v.findViewById(R.id.tvPulseWeather);
        tvPulseVibe = v.findViewById(R.id.tvPulseVibe);
        tvPulseRail = v.findViewById(R.id.tvPulseRail);
        llPulseSkeleton = v.findViewById(R.id.llPulseSkeleton);
        llPulseRows = v.findViewById(R.id.llPulseRows);
        llPulseOffline = v.findViewById(R.id.llPulseOffline);
        vPulseLiveDot = v.findViewById(R.id.vPulseLiveDot);

        NestedScrollView svRoot = v.findViewById(R.id.svHomeRoot);
        svRoot.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener) (nv, sx, sy, osx, osy) -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).setFabExtended(sy <= osy || sy < 40);
            }
        });

        btnPlan.setOnClickListener(x -> launchPlanFromQuery(etSearch));
        etSearch.setOnEditorActionListener((tv, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                launchPlanFromQuery(etSearch);
                return true;
            }
            return false;
        });

        btnExplore.setOnClickListener(x -> {
            String q = etSearch.getText() != null ? etSearch.getText().toString().trim() : "";
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openGuideWithQuery(q);
            }
        });

        int[] spotRes = {
                R.string.chip_gateway, R.string.chip_marine, R.string.chip_juhu,
                R.string.chip_csmt, R.string.chip_sealink
        };
        chipGroup.removeAllViews();
        for (int resId : spotRes) {
            String spot = getString(resId);
            Chip chip = new Chip(requireContext());
            chip.setText(spot);
            chip.setEnsureMinTouchTargetSize(true);
            chip.setChipCornerRadiusResource(R.dimen.radius_chip);
            chip.setOnClickListener(x -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).openPlanWithArgs(null, null, null, spot, null, null);
                }
            });
            chipGroup.addView(chip);
        }

        // Phase 0: Home SOS button navigates to the same SOS screen as Top Bar SOS
        v.findViewById(R.id.btnHomeSos).setOnClickListener(x -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).openSosScreen();
        });
        v.findViewById(R.id.cardHomeNearby).setOnClickListener(x -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).switchTab(R.id.nav_nearby);
        });
        v.findViewById(R.id.cardHomePlan).setOnClickListener(x -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).switchTab(R.id.nav_plan);
        });
        v.findViewById(R.id.cardHomeGuide).setOnClickListener(x -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).switchTab(R.id.nav_guide);
        });
        v.findViewById(R.id.cardHomeSuggestions).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), SuggestionsActivity.class)));
        v.findViewById(R.id.cardHomeBudget).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), ExpenseEstimatorActivity.class)));
        v.findViewById(R.id.cardHomeTrips).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), PreviousTripsActivity.class)));
        v.findViewById(R.id.tvLeaveFeedback).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), FeedbackActivity.class)));
        v.findViewById(R.id.btnPulseRetry).setOnClickListener(x -> loadWeather());

        setupFeedbackSlider(v);
        startPulseAnimation();
        loadWeather();
    }

    private void launchPlanFromQuery(EditText etSearch) {
        String q = etSearch.getText() != null ? etSearch.getText().toString().trim() : "";
        if (getActivity() instanceof MainActivity) {
            if (!q.isEmpty()) {
                ((MainActivity) getActivity()).openPlanWithArgs(null, null, null, q, null, null);
            } else {
                ((MainActivity) getActivity()).switchTab(R.id.nav_plan);
            }
        }
    }

    private void setupFeedbackSlider(View v) {
        rvSlider = v.findViewById(R.id.rvHomeFeedbackSlider);
        llDots = v.findViewById(R.id.llFeedbackDots);
        LinearLayoutManager lm = new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false);
        rvSlider.setLayoutManager(lm);
        sliderAdapter = new FeedbackSliderAdapter();
        rvSlider.setAdapter(sliderAdapter);
        PagerSnapHelper snapHelper = new PagerSnapHelper();
        snapHelper.attachToRecyclerView(rvSlider);

        rvSlider.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    View snapped = snapHelper.findSnapView(lm);
                    if (snapped != null) {
                        int pos = lm.getPosition(snapped);
                        updateSliderDots(pos, sliderAdapter.getItemCount());
                    }
                }
            }
        });
    }

    private void startPulseAnimation() {
        pulseAnimator = ObjectAnimator.ofFloat(vPulseLiveDot, "alpha", 1f, 0.25f);
        pulseAnimator.setDuration(900);
        pulseAnimator.setRepeatMode(ValueAnimator.REVERSE);
        pulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        pulseAnimator.start();
    }

    private void loadWeather() {
        llPulseOffline.setVisibility(View.GONE);
        llPulseSkeleton.setVisibility(View.VISIBLE);
        llPulseRows.setVisibility(View.GONE);
        skeletonAnimator = ObjectAnimator.ofFloat(llPulseSkeleton, "alpha", 0.45f, 0.9f);
        skeletonAnimator.setDuration(650);
        skeletonAnimator.setRepeatMode(ValueAnimator.REVERSE);
        skeletonAnimator.setRepeatCount(ValueAnimator.INFINITE);
        skeletonAnimator.start();

        GoogleMapsRestClient.fetchMumbaiWeather((temp, cond) -> {
            if (!isAdded()) return;
            if (skeletonAnimator != null) skeletonAnimator.cancel();
            llPulseSkeleton.setVisibility(View.GONE);
            llPulseRows.setVisibility(View.VISIBLE);
            updatePulseCard(temp, cond);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadFeedbacks();
    }

    @Override
    public void onDestroyView() {
        if (pulseAnimator != null) pulseAnimator.cancel();
        if (skeletonAnimator != null) skeletonAnimator.cancel();
        super.onDestroyView();
    }

    private void updatePulseCard(int tempC, String weatherLabel) {
        tvPulseTemp.setText(tempC + "°C");
        Calendar cal = Calendar.getInstance();
        int hour = cal.get(Calendar.HOUR_OF_DAY);
        int month = cal.get(Calendar.MONTH) + 1;

        String vibe = "Great for Heritage & Fort Walks";
        if (hour >= 11 && hour < 16) vibe = "Ideal for Museums, Cafes & Malls";
        else if (hour >= 16 && hour < 20) vibe = "Golden Hour: Marine Drive & Carter Rd";
        else if (hour >= 20 || hour < 5) vibe = "Evening Promenade & Nightlife";

        String railStatus = MumbaiTransitEngine.isPeakRushHour()
                ? "Peak Rush (Prefer AC Local / Metro)"
                : "Moderate Local Crowd";

        String coastNote = (month >= 6 && month <= 9)
                ? "Monsoon: Check High-Tide Alerts"
                : MumbaiTransitEngine.isDefaultNightFareTime()
                ? "Night Fare Active (+25% Taxi/Auto)"
                : "Sea Breeze: Pleasant";

        tvPulseWeather.setText(tempC + "°C · " + weatherLabel);
        tvPulseVibe.setText(vibe);
        tvPulseRail.setText(railStatus + " · " + coastNote);
    }

    private void loadFeedbacks() {
        List<FeedbackItem> items = LocalSathiDbHelper.getInstance(requireContext()).getAllFeedback();
        List<FeedbackItem> top = items.size() > 5 ? new ArrayList<>(items.subList(0, 5)) : items;
        sliderAdapter.submitList(top);
        updateSliderDots(0, top.size());
    }

    private void updateSliderDots(int activeIndex, int count) {
        if (!isAdded() || llDots == null) return;
        llDots.removeAllViews();
        for (int i = 0; i < count; i++) {
            View dot = new View(requireContext());
            int size = (int) (8 * getResources().getDisplayMetrics().density);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    i == activeIndex ? size * 2 : size, size);
            lp.setMargins(6, 0, 6, 0);
            dot.setLayoutParams(lp);
            dot.setBackgroundResource(R.drawable.bg_dot_shape);
            dot.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(),
                    i == activeIndex ? R.color.accent_gold_on_surface : R.color.outline_subtle));
            llDots.addView(dot);
        }
    }

    private static class FeedbackSliderAdapter extends ListAdapter<FeedbackItem, FeedbackSliderAdapter.SlideVH> {
        protected FeedbackSliderAdapter() {
            super(new DiffUtil.ItemCallback<FeedbackItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull FeedbackItem oldItem, @NonNull FeedbackItem newItem) {
                    return oldItem.id == newItem.id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull FeedbackItem oldItem, @NonNull FeedbackItem newItem) {
                    return oldItem.rating == newItem.rating
                            && Objects.equals(oldItem.userName, newItem.userName)
                            && Objects.equals(oldItem.suggestion, newItem.suggestion)
                            && Objects.equals(oldItem.problem, newItem.problem);
                }
            });
        }

        @NonNull
        @Override
        public SlideVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View item = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_feedback_slide, parent, false);
            return new SlideVH(item);
        }

        @Override
        public void onBindViewHolder(@NonNull SlideVH h, int position) {
            FeedbackItem f = getItem(position);
            h.tvUser.setText(f.userName);
            h.tvRating.setText(String.valueOf(f.rating));
            String txt = (f.suggestion != null && !f.suggestion.isEmpty()) ? f.suggestion : f.problem;
            h.tvQuote.setText("\"" + txt + "\"");
        }

        static class SlideVH extends RecyclerView.ViewHolder {
            final TextView tvUser, tvRating, tvQuote;

            SlideVH(@NonNull View itemView) {
                super(itemView);
                tvUser = itemView.findViewById(R.id.tvSlideUser);
                tvRating = itemView.findViewById(R.id.tvSlideRating);
                tvQuote = itemView.findViewById(R.id.tvSlideQuote);
            }
        }
    }
}
