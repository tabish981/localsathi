package com.localsathi.app.ui;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.webkit.WebView;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.card.MaterialCardView;
import com.localsathi.app.R;
import com.localsathi.app.data.LocalSathiDbHelper;
import com.localsathi.app.data.MumbaiPlacesData;
import com.localsathi.app.data.SessionManager;
import com.localsathi.app.model.CityPlace;
import com.localsathi.app.model.TransitRouteInfo;
import com.localsathi.app.service.GoogleMapsRestClient;
import com.localsathi.app.service.MumbaiTransitEngine;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class PlanJourneyFragment extends Fragment {

    private HybridMapHost mapHost;
    private FusedLocationProviderClient fusedClient;

    private EditText etFrom, etTo;
    private MaterialCardView llResultsSheet, cardAlerts;
    private BottomSheetBehavior<MaterialCardView> resultsBehavior;
    private LinearLayout llModeButtons, llTrainClass, llTaxiBox, llCabBooking, llTransitRoutes;
    private TextView tvAlerts, tvModeSummary, tvSmartBudgetHeader, tvSmartBudgetBreakdown, tvPlanTravCount;
    private CompoundButton cbNightFare;
    private MaterialButtonToggleGroup tgTrainClass;
    private RecyclerView rvWayPlaces;
    private WayPlaceAdapter wayAdapter;

    private Double fromLat = null, fromLng = null, toLat = null, toLng = null;
    private String selectedMode = "Train";
    private String trainClass = "second";
    private boolean nightFare = MumbaiTransitEngine.isDefaultNightFareTime();
    private int numTravelers = 1;
    private double currentDistKm = 0;
    private int currentTimeMins = 0;
    private int currentModeCost = 0;
    private boolean pendingAutoSearchGps = false;

    private final String[] MODES = {"Train", "Metro", "Bus", "Walk", "Taxi", "Cab"};

    private final ActivityResultLauncher<String> gpsPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!isAdded()) return;
                if (granted) {
                    fillGpsAsSource(pendingAutoSearchGps);
                } else {
                    Context ctx = getContext();
                    if (ctx != null) {
                        Toast.makeText(ctx, "Enter source manually or allow Location permission", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_plan_journey, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        Activity act = getActivity();
        if (act != null) {
            fusedClient = LocationServices.getFusedLocationProviderClient(act);
        }

        etFrom = v.findViewById(R.id.etPlanFrom);
        etTo = v.findViewById(R.id.etPlanTo);
        llResultsSheet = v.findViewById(R.id.llPlanResultsContainer);
        if (llResultsSheet != null) {
            try {
                resultsBehavior = BottomSheetBehavior.from(llResultsSheet);
                resultsBehavior.setState(BottomSheetBehavior.STATE_HIDDEN);
                v.post(() -> {
                    if (!isAdded() || resultsBehavior == null) return;
                    int h = v.getHeight();
                    if (h > 0) resultsBehavior.setPeekHeight((int) (h * 0.44f), false);
                });
            } catch (Exception e) {
                resultsBehavior = null;
            }
        }

        NestedScrollView svResults = v.findViewById(R.id.svPlanResultsScroll);
        if (svResults != null) {
            svResults.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener) (nv, sx, sy, osx, osy) -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).setFabExtended(sy <= osy || sy < 30);
                }
            });
        }

        cardAlerts = v.findViewById(R.id.cardPlanAlerts);
        View btnDismiss = v.findViewById(R.id.btnDismissPlanAlert);
        if (btnDismiss != null && cardAlerts != null) {
            btnDismiss.setOnClickListener(x -> cardAlerts.setVisibility(View.GONE));
        }

        llModeButtons = v.findViewById(R.id.llModeButtons);
        llTrainClass = v.findViewById(R.id.llTrainClassBox);
        llTaxiBox = v.findViewById(R.id.llTaxiAssistantBox);
        llCabBooking = v.findViewById(R.id.llCabBooking);
        llTransitRoutes = v.findViewById(R.id.llTransitRoutes);

        tvAlerts = v.findViewById(R.id.tvPlanAlerts);
        tvModeSummary = v.findViewById(R.id.tvModeSummary);
        tvSmartBudgetHeader = v.findViewById(R.id.tvSmartBudgetHeader);
        tvSmartBudgetBreakdown = v.findViewById(R.id.tvSmartBudgetBreakdown);
        tvPlanTravCount = v.findViewById(R.id.tvPlanTravCount);
        cbNightFare = v.findViewById(R.id.cbNightFare);
        if (cbNightFare != null) {
            cbNightFare.setChecked(nightFare);
            cbNightFare.setOnCheckedChangeListener((btn, checked) -> {
                nightFare = checked;
                recomputeModeSummary();
            });
        }

        rvWayPlaces = v.findViewById(R.id.rvWayPlaces);
        Context ctx = getContext();
        if (rvWayPlaces != null && ctx != null) {
            rvWayPlaces.setLayoutManager(new LinearLayoutManager(ctx, LinearLayoutManager.HORIZONTAL, false));
            wayAdapter = new WayPlaceAdapter();
            rvWayPlaces.setAdapter(wayAdapter);
        }

        View btnGps = v.findViewById(R.id.btnPlanGps);
        if (btnGps != null) btnGps.setOnClickListener(x -> fillGpsAsSource(false));
        View btnSwap = v.findViewById(R.id.btnPlanSwap);
        if (btnSwap != null) btnSwap.setOnClickListener(x -> swapLocations());
        View btnClear = v.findViewById(R.id.btnPlanClear);
        if (btnClear != null) btnClear.setOnClickListener(x -> clearLocations());
        View btnSearch = v.findViewById(R.id.btnSearchJourney);
        if (btnSearch != null) btnSearch.setOnClickListener(x -> handleManualSearch());

        if (etTo != null) {
            etTo.setOnEditorActionListener((tv, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    handleManualSearch();
                    return true;
                }
                return false;
            });
        }

        View btnMinus = v.findViewById(R.id.btnPlanTravMinus);
        if (btnMinus != null) {
            btnMinus.setOnClickListener(x -> {
                if (numTravelers > 1) numTravelers--;
                refreshSmartBudget();
            });
        }
        View btnPlus = v.findViewById(R.id.btnPlanTravPlus);
        if (btnPlus != null) {
            btnPlus.setOnClickListener(x -> {
                numTravelers++;
                refreshSmartBudget();
            });
        }

        tgTrainClass = v.findViewById(R.id.tgTrainClass);
        if (tgTrainClass != null) {
            tgTrainClass.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
                if (!isChecked) return;
                if (checkedId == R.id.btnClassFirst) switchTrainClass("first");
                else if (checkedId == R.id.btnClassAc) switchTrainClass("ac");
                else switchTrainClass("second");
            });
        }

        View btnUber = v.findViewById(R.id.btnBookUber);
        if (btnUber != null) btnUber.setOnClickListener(x -> openCabLink("uber"));
        View btnOla = v.findViewById(R.id.btnBookOla);
        if (btnOla != null) btnOla.setOnClickListener(x -> openCabLink("ola"));
        View btnRapido = v.findViewById(R.id.btnBookRapido);
        if (btnRapido != null) btnRapido.setOnClickListener(x -> openCabLink("rapido"));

        WebView webMap = v.findViewById(R.id.planOsmWeb);
        View toggleBtn = v.findViewById(R.id.tvPlanMapToggle);
        mapHost = new HybridMapHost(this, v, R.id.planGoogleContainer, webMap, toggleBtn);
        mapHost.init(() -> {
            if (!isAdded()) return;
            mapHost.moveCamera(19.0760, 72.8777, 11.8f);
        });

        buildModeButtons();
        handleIncomingArguments(getArguments());
    }

    public void applyExternalArguments(Bundle args) {
        if (!isAdded()) return;
        handleIncomingArguments(args);
    }

    @Override
    public void onDestroyView() {
        if (mapHost != null) mapHost.destroy();
        super.onDestroyView();
    }

    private void swapLocations() {
        if (etFrom == null || etTo == null) return;
        String f = etFrom.getText() != null ? etFrom.getText().toString() : "";
        String t = etTo.getText() != null ? etTo.getText().toString() : "";
        etFrom.setText(t);
        etTo.setText(f);
        Double tmpLat = fromLat, tmpLng = fromLng;
        fromLat = toLat;
        fromLng = toLng;
        toLat = tmpLat;
        toLng = tmpLng;
    }

    private void clearLocations() {
        if (etFrom != null) etFrom.setText("");
        if (etTo != null) etTo.setText("");
        fromLat = null;
        fromLng = null;
        toLat = null;
        toLng = null;
        if (resultsBehavior != null) {
            resultsBehavior.setState(BottomSheetBehavior.STATE_HIDDEN);
        } else if (llResultsSheet != null) {
            llResultsSheet.setVisibility(View.GONE);
        }
    }

    private int iconForMode(String mode) {
        switch (mode) {
            case "Metro": return R.drawable.ic_metro;
            case "Bus": return R.drawable.ic_bus;
            case "Walk": return R.drawable.ic_walk;
            case "Taxi":
            case "Cab": return R.drawable.ic_taxi;
            default: return R.drawable.ic_train;
        }
    }

    private String labelForMode(String mode) {
        switch (mode) {
            case "Metro": return getString(R.string.mode_metro);
            case "Bus": return getString(R.string.mode_bus);
            case "Walk": return getString(R.string.mode_walk);
            case "Taxi": return getString(R.string.mode_taxi);
            case "Cab": return getString(R.string.mode_cab);
            default: return getString(R.string.mode_train);
        }
    }

    private void buildModeButtons() {
        if (llModeButtons == null) return;
        Context ctx = getContext();
        if (ctx == null) return;

        llModeButtons.removeAllViews();
        LayoutInflater inf = LayoutInflater.from(ctx);
        double estDist = currentDistKm > 0 ? currentDistKm : 8.0;

        for (String mode : MODES) {
            View cardView = inf.inflate(R.layout.item_mode_card, llModeButtons, false);
            MaterialCardView root = cardView.findViewById(R.id.cardModeRoot);
            ImageView ivIcon = cardView.findViewById(R.id.ivModeIcon);
            TextView tvTitle = cardView.findViewById(R.id.tvModeTitle);
            TextView tvPriceTime = cardView.findViewById(R.id.tvModePriceTime);
            TextView tvBadge = cardView.findViewById(R.id.tvModeBadge);

            ivIcon.setImageResource(iconForMode(mode));
            tvTitle.setText(labelForMode(mode));

            int estFare = estimateFareForMode(mode, estDist);
            int estMins = estimateMinsForMode(mode, estDist);
            tvPriceTime.setText("₹" + estFare + " · " + estMins + "m");

            if ("Metro".equals(mode) || "Train".equals(mode)) {
                tvBadge.setVisibility(View.VISIBLE);
                tvBadge.setText(getString("Train".equals(mode) ? R.string.badge_cheapest : R.string.badge_fastest));
                tvBadge.setTextColor(ContextCompat.getColor(ctx,
                        "Train".equals(mode) ? R.color.success_green : R.color.info_cyan));
            } else if ("Walk".equals(mode)) {
                tvBadge.setVisibility(View.VISIBLE);
                tvBadge.setText("Free");
                tvBadge.setTextColor(ContextCompat.getColor(ctx, R.color.success_green));
            }

            root.setTag(mode);
            root.setOnClickListener(v -> {
                selectedMode = mode;
                updateModeButtonStyles();
                fetchAndDrawModeRoute();
            });
            llModeButtons.addView(cardView);
        }
        updateModeButtonStyles();
    }

    private int estimateFareForMode(String mode, double distKm) {
        switch (mode) {
            case "Train": return MumbaiTransitEngine.calculateTrainFare(distKm, "", trainClass);
            case "Metro": return MumbaiTransitEngine.calculateMetroFare(distKm);
            case "Bus": return MumbaiTransitEngine.busFare(distKm);
            case "Taxi": return MumbaiTransitEngine.taxiFare(distKm, nightFare);
            case "Cab": return MumbaiTransitEngine.cabFare(distKm);
            default: return 0;
        }
    }

    private int estimateMinsForMode(String mode, double distKm) {
        double speed;
        switch (mode) {
            case "Train": speed = 36.0; break;
            case "Metro": speed = 32.0; break;
            case "Bus": speed = 18.0; break;
            case "Walk": speed = 4.8; break;
            default: speed = 24.0; break;
        }
        return Math.max(3, (int) Math.round((distKm / speed) * 60.0));
    }

    private void updateModeButtonStyles() {
        if (llModeButtons == null) return;
        Context ctx = getContext();
        if (ctx == null) return;

        for (int i = 0; i < llModeButtons.getChildCount(); i++) {
            MaterialCardView card = (MaterialCardView) llModeButtons.getChildAt(i);
            String mode = String.valueOf(card.getTag());
            boolean active = mode.equals(selectedMode);
            card.setStrokeColor(ContextCompat.getColor(ctx,
                    active ? R.color.brand_gold : R.color.outline_subtle));
            card.setStrokeWidth(active ? 5 : 2);
            card.setCardBackgroundColor(ContextCompat.getColor(ctx,
                    active ? R.color.surface_hero : R.color.surface_card));
        }
        if (llTrainClass != null) {
            llTrainClass.setVisibility("Train".equals(selectedMode) ? View.VISIBLE : View.GONE);
        }
        if (llTaxiBox != null) {
            llTaxiBox.setVisibility(("Taxi".equals(selectedMode) || "Cab".equals(selectedMode)) ? View.VISIBLE : View.GONE);
        }
        if (llCabBooking != null) {
            llCabBooking.setVisibility(("Cab".equals(selectedMode) || "Taxi".equals(selectedMode)) ? View.VISIBLE : View.GONE);
        }
    }

    private void handleIncomingArguments(@Nullable Bundle args) {
        if (args == null || !isAdded()) return;

        String fQuery = args.getString("from_query");
        String tQuery = args.getString("to_query");
        if (args.containsKey("from_lat") && args.containsKey("from_lng")) {
            fromLat = args.getDouble("from_lat");
            fromLng = args.getDouble("from_lng");
            if (etFrom != null) etFrom.setText(fQuery != null ? fQuery : "My Current Location");
        } else if (fQuery != null && !fQuery.isEmpty()) {
            fromLat = null;
            fromLng = null;
            if (etFrom != null) etFrom.setText(fQuery);
        }

        if (args.containsKey("to_lat") && args.containsKey("to_lng")) {
            toLat = args.getDouble("to_lat");
            toLng = args.getDouble("to_lng");
        } else {
            toLat = null;
            toLng = null;
        }
        if (tQuery != null && !tQuery.isEmpty() && etTo != null) {
            etTo.setText(tQuery);
        }

        if (toLat != null && fromLat != null && toLng != null && fromLng != null) {
            executeRouteSearch();
        } else if (tQuery != null && !tQuery.isEmpty()) {
            Context ctx = getContext();
            if (ctx == null) return;
            if (toLat == null || toLng == null) {
                GoogleMapsRestClient.resolvePlaceLatLng(ctx, tQuery, (lat, lng, name, found) -> {
                    if (!isAdded() || !found) return;
                    toLat = lat;
                    toLng = lng;
                    ensureSourceAndRun(fQuery);
                });
            } else {
                ensureSourceAndRun(fQuery);
            }
        }
    }

    private void ensureSourceAndRun(String fQuery) {
        if (!isAdded()) return;
        if (fromLat != null && fromLng != null) {
            executeRouteSearch();
        } else if (fQuery != null && !fQuery.isEmpty()) {
            Context ctx = getContext();
            if (ctx == null) return;
            GoogleMapsRestClient.resolvePlaceLatLng(ctx, fQuery, (lat, lng, name, found) -> {
                if (isAdded() && found) {
                    fromLat = lat;
                    fromLng = lng;
                    executeRouteSearch();
                }
            });
        } else {
            fillGpsAsSource(true);
        }
    }

    private void fillGpsAsSource(boolean autoSearchAfter) {
        if (!isAdded()) return;
        Context ctx = getContext();
        if (ctx == null) return;

        pendingAutoSearchGps = autoSearchAfter;
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            gpsPermLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
            return;
        }

        if (fusedClient == null) return;
        try {
            fusedClient.getLastLocation().addOnSuccessListener(loc -> {
                if (!isAdded()) return;
                if (loc != null) {
                    applyGpsLocation(loc.getLatitude(), loc.getLongitude(), autoSearchAfter);
                } else {
                    try {
                        fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                                .addOnSuccessListener(fresh -> {
                                    if (!isAdded()) return;
                                    if (fresh != null) {
                                        applyGpsLocation(fresh.getLatitude(), fresh.getLongitude(), autoSearchAfter);
                                    } else if (autoSearchAfter) {
                                        Context currentCtx = getContext();
                                        if (currentCtx != null) {
                                            Toast.makeText(currentCtx, "GPS unavailable. Please type your starting location.", Toast.LENGTH_SHORT).show();
                                        }
                                    }
                                });
                    } catch (SecurityException ignored) {}
                }
            });
        } catch (SecurityException ignored) {}
    }

    private void applyGpsLocation(double lat, double lng, boolean autoSearchAfter) {
        if (!isAdded()) return;
        fromLat = lat;
        fromLng = lng;
        if (etFrom != null) etFrom.setText("My Current Location");
        if (mapHost != null) mapHost.setUserLocation(lat, lng);

        Context ctx = getContext();
        Activity act = getActivity();
        if (ctx != null && act != null) {
            new Thread(() -> {
                try {
                    List<Address> list = new Geocoder(ctx, Locale.getDefault())
                            .getFromLocation(lat, lng, 1);
                    if (list != null && !list.isEmpty() && isAdded()) {
                        String addr = list.get(0).getAddressLine(0);
                        act.runOnUiThread(() -> {
                            if (isAdded() && etFrom != null && "My Current Location".equals(etFrom.getText().toString())) {
                                etFrom.setText(addr);
                            }
                        });
                    }
                } catch (Exception ignored) {}
            }).start();
        }

        if (autoSearchAfter && toLat != null && toLng != null) {
            executeRouteSearch();
        }
    }

    private void handleManualSearch() {
        if (!isAdded()) return;
        Context ctx = getContext();
        if (ctx == null) return;

        String fText = etFrom != null && etFrom.getText() != null ? etFrom.getText().toString().trim() : "";
        String tText = etTo != null && etTo.getText() != null ? etTo.getText().toString().trim() : "";
        if (tText.isEmpty()) {
            Toast.makeText(ctx, "Please enter destination", Toast.LENGTH_SHORT).show();
            return;
        }

        if (fText.isEmpty()) {
            GoogleMapsRestClient.resolvePlaceLatLng(ctx, tText, (lat, lng, name, found) -> {
                if (!isAdded()) return;
                if (!found) {
                    Context currentCtx = getContext();
                    if (currentCtx != null) {
                        Toast.makeText(currentCtx, "Could not find destination", Toast.LENGTH_SHORT).show();
                    }
                    return;
                }
                toLat = lat;
                toLng = lng;
                fillGpsAsSource(true);
            });
            return;
        }

        GoogleMapsRestClient.resolvePlaceLatLng(ctx, fText, (fLat, fLng, fn, fOk) -> {
            if (!isAdded()) return;
            if (!fOk) {
                Context currentCtx = getContext();
                if (currentCtx != null) {
                    Toast.makeText(currentCtx, "Could not locate source: " + fText, Toast.LENGTH_SHORT).show();
                }
                return;
            }
            fromLat = fLat;
            fromLng = fLng;
            Context currentCtx = getContext();
            if (currentCtx == null) return;

            GoogleMapsRestClient.resolvePlaceLatLng(currentCtx, tText, (tLat, tLng, tn, tOk) -> {
                if (!isAdded()) return;
                if (!tOk) {
                    Context latestCtx = getContext();
                    if (latestCtx != null) {
                        Toast.makeText(latestCtx, "Could not locate destination: " + tText, Toast.LENGTH_SHORT).show();
                    }
                    return;
                }
                toLat = tLat;
                toLng = tLng;
                executeRouteSearch();
            });
        });
    }

    private void executeRouteSearch() {
        if (!isAdded() || fromLat == null || fromLng == null || toLat == null || toLng == null) return;
        Context ctx = getContext();
        if (ctx == null) return;

        selectedMode = "Train";
        if (cardAlerts != null) cardAlerts.setVisibility(View.VISIBLE);
        if (llResultsSheet != null) {
            llResultsSheet.setVisibility(View.VISIBLE);
            if (resultsBehavior != null) {
                resultsBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
            }
        }

        double straightDist = MumbaiTransitEngine.haversineKm(fromLat, fromLng, toLat, toLng);
        currentDistKm = straightDist;
        buildModeButtons();
        fetchAndDrawModeRoute();

        int estCost = MumbaiTransitEngine.calculateTrainFare(straightDist, "", trainClass);
        long uid = new SessionManager(ctx).getActiveUserId();
        String fromLabel = etFrom != null && etFrom.getText() != null ? etFrom.getText().toString().trim() : "";
        String toLabel = etTo != null && etTo.getText() != null ? etTo.getText().toString().trim() : "";
        LocalSathiDbHelper.getInstance(ctx).saveTrip(
                uid,
                fromLabel.isEmpty() ? "Current Location" : fromLabel,
                toLabel.isEmpty() ? "Destination" : toLabel,
                selectedMode,
                String.format(Locale.US, "%.2f", straightDist),
                String.valueOf(estCost));

        double midLat = (fromLat + toLat) / 2.0;
        double midLng = (fromLng + toLng) / 2.0;
        List<CityPlace> wayList = new ArrayList<>();
        for (CityPlace cp : MumbaiPlacesData.getAllPlaces()) {
            if (MumbaiTransitEngine.haversineKm(midLat, midLng, cp.lat, cp.lng) <= 6.0) {
                wayList.add(cp);
            }
            if (wayList.size() >= 6) break;
        }
        if (wayAdapter != null) {
            wayAdapter.submitList(wayList);
        }
    }

    private void fetchAndDrawModeRoute() {
        if (!isAdded() || fromLat == null || fromLng == null || toLat == null || toLng == null) return;
        updateTransitAlerts();

        GoogleMapsRestClient.fetchDirections(fromLat, fromLng, toLat, toLng, selectedMode, trainClass,
                (distKm, durationMins, routes, encodedPoly, note) -> {
                    if (!isAdded()) return;
                    currentDistKm = distKm;
                    currentTimeMins = durationMins;
                    buildModeButtons();
                    recomputeModeSummary();
                    drawRouteOnMap(encodedPoly);
                    renderTransitRoutes(routes, note);
                });
    }

    private void switchTrainClass(String cls) {
        trainClass = cls;
        recomputeModeSummary();
        fetchAndDrawModeRoute();
    }

    private void recomputeModeSummary() {
        if (!isAdded()) return;
        currentModeCost = estimateFareForMode(selectedMode, currentDistKm);
        if (tvModeSummary != null) {
            tvModeSummary.setText(labelForMode(selectedMode) + "  ·  "
                    + String.format(Locale.US, "%.2f km", currentDistKm)
                    + "  ·  " + currentTimeMins + " min  ·  ₹" + currentModeCost);
        }
        refreshSmartBudget();
    }

    private void refreshSmartBudget() {
        if (!isAdded()) return;
        if (tvPlanTravCount != null) {
            tvPlanTravCount.setText(String.valueOf(numTravelers));
        }
        if (tvSmartBudgetHeader != null) {
            tvSmartBudgetHeader.setText(getString(R.string.smart_budget_mins_fmt, currentTimeMins));
        }
        boolean veh = "Cab".equals(selectedMode) || "Taxi".equals(selectedMode);
        int mult = veh ? (int) Math.ceil(numTravelers / 4.0) : numTravelers;
        int travelCost = currentModeCost * mult;
        int mealRate = currentTimeMins > 180 ? 600 : currentTimeMins > 90 ? 350 : currentTimeMins > 30 ? 180 : 50;
        int foodCost = mealRate * numTravelers;
        int safety = (int) Math.ceil((travelCost + foodCost) * 0.10);
        int total = travelCost + foodCost + safety;
        if (tvSmartBudgetBreakdown != null) {
            tvSmartBudgetBreakdown.setText("Travel: ₹" + travelCost + "  ·  Food: ₹" + foodCost
                    + "  ·  Safety: ₹" + safety + "  ·  Total: ₹" + total);
        }
    }

    private void updateTransitAlerts() {
        if (!isAdded() || fromLat == null || fromLng == null || toLat == null || toLng == null) return;
        List<String> lines = new ArrayList<>();
        if (MumbaiTransitEngine.isPeakRushHour()) {
            lines.add("Peak Rush Hour (8:30–11 AM / 5:30–8:30 PM): Expect heavy local train crowds. Prefer First Class, AC Local, or Metro.");
        }
        if (MumbaiTransitEngine.isSouthMumbaiZone(fromLat, fromLng, toLat, toLng)) {
            lines.add("South Mumbai Zone: Auto-rickshaws are NOT allowed south of Bandra/Sion. Use Kaali-Peeli Taxi (min ₹28), BEST Bus, or Rail.");
        } else {
            lines.add("Suburban Auto Estimate: ~₹" + MumbaiTransitEngine.autoFare(currentDistKm, nightFare) + " (min ₹23 / 1.5 km).");
        }
        if (tvAlerts != null) {
            tvAlerts.setText(String.join("\n", lines));
        }
    }

    private void drawRouteOnMap(String encodedPoly) {
        if (!isAdded() || mapHost == null || fromLat == null || fromLng == null || toLat == null || toLng == null) return;
        int color = "Train".equals(selectedMode) ? 0xFF38BDF8 : ("Metro".equals(selectedMode) ? 0xFF22C55E : 0xFFFFD700);
        mapHost.showRoute(fromLat, fromLng, toLat, toLng, encodedPoly, color);
    }

    private void renderTransitRoutes(List<TransitRouteInfo> routes, String note) {
        if (!isAdded() || llTransitRoutes == null) return;
        Context ctx = getContext();
        if (ctx == null) return;

        llTransitRoutes.removeAllViews();
        if (note != null && !note.isEmpty()) {
            TextView tvNote = new TextView(ctx);
            tvNote.setText(note);
            tvNote.setTextColor(ContextCompat.getColor(ctx, R.color.accent_gold_on_surface));
            tvNote.setPadding(8, 8, 8, 8);
            llTransitRoutes.addView(tvNote);
        }
        for (TransitRouteInfo r : routes) {
            MaterialCardView card = new MaterialCardView(ctx);
            card.setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.surface_subtle));
            card.setRadius(getResources().getDimension(R.dimen.radius_chip));
            card.setStrokeWidth(2);
            card.setStrokeColor(ContextCompat.getColor(ctx, R.color.outline_subtle));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, 12);
            card.setLayoutParams(lp);

            TextView tv = new TextView(ctx);
            tv.setText(r.serviceName + " [" + r.lineLabel + "]  ·  ₹" + r.costInr + "\n" + r.instructions);
            tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
            tv.setTextSize(13f);
            tv.setPadding(28, 22, 28, 22);
            card.addView(tv);

            card.setOnClickListener(v -> {
                currentDistKm = r.distanceKm;
                currentTimeMins = r.timeMins;
                currentModeCost = r.costInr;
                recomputeModeSummary();
                drawRouteOnMap(r.encodedPolyline);
            });
            llTransitRoutes.addView(card);
        }
    }

    private void openCabLink(String provider) {
        if (!isAdded() || fromLat == null || fromLng == null || toLat == null || toLng == null) return;
        String url;
        if ("uber".equals(provider)) {
            url = "https://m.uber.com/ul/?action=setPickup&pickup[latitude]=" + fromLat + "&pickup[longitude]=" + fromLng
                    + "&dropoff[latitude]=" + toLat + "&dropoff[longitude]=" + toLng;
        } else if ("ola".equals(provider)) {
            url = "https://book.olacabs.com/?pickup_lat=" + fromLat + "&pickup_lng=" + fromLng
                    + "&drop_lat=" + toLat + "&drop_lng=" + toLng;
        } else {
            url = "https://www.rapido.bike/";
        }
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    }

    private class WayPlaceAdapter extends ListAdapter<CityPlace, WayPlaceAdapter.WayVH> {
        protected WayPlaceAdapter() {
            super(new DiffUtil.ItemCallback<CityPlace>() {
                @Override
                public boolean areItemsTheSame(@NonNull CityPlace a, @NonNull CityPlace b) {
                    return Objects.equals(a.key, b.key);
                }

                @Override
                public boolean areContentsTheSame(@NonNull CityPlace a, @NonNull CityPlace b) {
                    return Objects.equals(a.title, b.title);
                }
            });
        }

        @NonNull
        @Override
        public WayVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new WayVH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_way_place, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull WayVH h, int pos) {
            CityPlace cp = getItem(pos);
            h.ivThumb.setImageResource(cp.drawableResId);
            h.tvTitle.setText(cp.title);
            h.tvSub.setText(cp.region + " · " + cp.nearestStation);
            h.itemView.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).openGuideWithQuery(cp.title);
                }
            });
        }

        class WayVH extends RecyclerView.ViewHolder {
            final ImageView ivThumb;
            final TextView tvTitle, tvSub;

            WayVH(@NonNull View itemView) {
                super(itemView);
                ivThumb = itemView.findViewById(R.id.ivWayThumb);
                tvTitle = itemView.findViewById(R.id.tvWayTitle);
                tvSub = itemView.findViewById(R.id.tvWaySub);
            }
        }
    }
}
