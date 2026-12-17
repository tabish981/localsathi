package com.localsathi.app.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.webkit.WebView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.slider.Slider;
import com.localsathi.app.R;
import com.localsathi.app.model.NearbyPlace;
import com.localsathi.app.service.GoogleMapsRestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class NearbyFragment extends Fragment {

    private HybridMapHost mapHost;
    private FusedLocationProviderClient fusedClient;
    private double userLat = 19.0760, userLng = 72.8777;
    private int selectedRadiusKm = 2;
    private String currentKeyword = "bus stop railway station metro station";
    private int selectedPosition = -1;

    private RecyclerView rvPlaces;
    private View llSkeleton, tvEmpty, tvOfflineBanner;
    private EditText etSearch;
    private TextView tvRadiusLabel;
    private Slider sliderRadius;
    private Chip btnTransport, btnFood, btnHotels, btnLocal;
    private BottomSheetBehavior<MaterialCardView> sheetBehavior;
    private NearbyAdapter adapter;

    private final ActivityResultLauncher<String> locPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) fetchUserLocation();
                else searchNearby(currentKeyword);
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_nearby, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        fusedClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        etSearch = v.findViewById(R.id.etNearbySearch);
        llSkeleton = v.findViewById(R.id.llNearbySkeleton);
        tvEmpty = v.findViewById(R.id.tvNearbyEmpty);
        tvOfflineBanner = v.findViewById(R.id.tvNearbyOfflineBanner);
        tvRadiusLabel = v.findViewById(R.id.tvNearbyRadiusLabel);
        sliderRadius = v.findViewById(R.id.sliderNearbyRadius);
        rvPlaces = v.findViewById(R.id.rvNearbyPlaces);
        rvPlaces.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new NearbyAdapter();
        rvPlaces.setAdapter(adapter);

        rvPlaces.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).setFabExtended(dy <= 0);
                }
            }
        });

        MaterialCardView sheetCard = v.findViewById(R.id.nearbyBottomSheet);
        sheetBehavior = BottomSheetBehavior.from(sheetCard);
        sheetCard.post(() -> {
            if (!isAdded()) return;
            int totalH = v.getHeight();
            if (totalH > 0) {
                // Keep ~45% map visible on peek (~55% sheet peek, or ~38% when height allows)
                int peek = (int) (totalH * 0.54f);
                sheetBehavior.setPeekHeight(peek, false);
            }
        });

        btnTransport = v.findViewById(R.id.btnFilterTransport);
        btnFood = v.findViewById(R.id.btnFilterFood);
        btnHotels = v.findViewById(R.id.btnFilterHotels);
        btnLocal = v.findViewById(R.id.btnFilterLocal);

        tvRadiusLabel.setText(getString(R.string.nearby_radius_fmt, selectedRadiusKm));
        sliderRadius.addOnChangeListener((slider, value, fromUser) -> {
            selectedRadiusKm = Math.round(value);
            tvRadiusLabel.setText(getString(R.string.nearby_radius_fmt, selectedRadiusKm));
        });
        sliderRadius.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override public void onStartTrackingTouch(@NonNull Slider slider) {}
            @Override public void onStopTrackingTouch(@NonNull Slider slider) {
                searchNearby(currentKeyword);
            }
        });

        v.findViewById(R.id.btnNearbySearch).setOnClickListener(x -> runSearchFromInput());
        etSearch.setOnEditorActionListener((tv, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                runSearchFromInput();
                return true;
            }
            return false;
        });

        btnTransport.setOnClickListener(x -> {
            currentKeyword = "bus stop railway station metro station";
            searchNearby(currentKeyword);
        });
        btnFood.setOnClickListener(x -> {
            currentKeyword = "restaurant cafe street food";
            searchNearby(currentKeyword);
        });
        btnHotels.setOnClickListener(x -> {
            currentKeyword = "hotel lodge";
            searchNearby(currentKeyword);
        });
        btnLocal.setOnClickListener(x -> {
            currentKeyword = "local market grocery store medical store";
            searchNearby(currentKeyword);
        });

        v.findViewById(R.id.btnNearbyMyLoc).setOnClickListener(x -> checkAndRequestLocation());

        if (getArguments() != null && getArguments().containsKey("search_query")) {
            applyExternalQueryInternal(getArguments().getString("search_query", currentKeyword), false);
        }

        WebView webMap = v.findViewById(R.id.nearbyOsmWeb);
        View toggleBtn = v.findViewById(R.id.tvNearbyMapToggle);
        mapHost = new HybridMapHost(this, v, R.id.nearbyGoogleContainer, webMap, toggleBtn);
        mapHost.setOnPinClickListener(index -> {
            selectedPosition = index;
            adapter.notifyDataSetChanged();
            if (index >= 0 && index < adapter.getItemCount()) {
                rvPlaces.smoothScrollToPosition(index);
            }
        });
        mapHost.init(() -> {
            if (!isAdded()) return;
            mapHost.moveCamera(userLat, userLng, 14f);
        });

        checkAndRequestLocation();
    }

    public void applyExternalQuery(String query) {
        if (!isAdded()) return;
        applyExternalQueryInternal(query, true);
    }

    private void applyExternalQueryInternal(String query, boolean triggerSearch) {
        if (query == null || query.trim().isEmpty()) return;
        currentKeyword = query.trim();
        etSearch.setText(currentKeyword);
        selectedRadiusKm = 5;
        sliderRadius.setValue(5f);
        tvRadiusLabel.setText(getString(R.string.nearby_radius_fmt, 5));
        btnTransport.setChecked(false);
        btnFood.setChecked(false);
        btnHotels.setChecked(false);
        btnLocal.setChecked(false);
        if (triggerSearch) {
            searchNearby(currentKeyword);
        }
    }

    private void runSearchFromInput() {
        String q = etSearch.getText() != null ? etSearch.getText().toString().trim() : "";
        if (!q.isEmpty()) {
            currentKeyword = q;
            btnTransport.setChecked(false);
            btnFood.setChecked(false);
            btnHotels.setChecked(false);
            btnLocal.setChecked(false);
            searchNearby(currentKeyword);
        }
    }

    @Override
    public void onDestroyView() {
        if (mapHost != null) mapHost.destroy();
        super.onDestroyView();
    }

    private void checkAndRequestLocation() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            fetchUserLocation();
        } else {
            locPermLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    private void fetchUserLocation() {
        try {
            if (mapHost != null) mapHost.setMyLocationEnabled(true);
            fusedClient.getLastLocation().addOnSuccessListener(loc -> {
                if (!isAdded()) return;
                if (loc != null) {
                    applyUserLocation(loc.getLatitude(), loc.getLongitude());
                } else {
                    try {
                        fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                                .addOnSuccessListener(fresh -> {
                                    if (!isAdded()) return;
                                    if (fresh != null) {
                                        applyUserLocation(fresh.getLatitude(), fresh.getLongitude());
                                    } else {
                                        searchNearby(currentKeyword);
                                    }
                                });
                    } catch (SecurityException e) {
                        searchNearby(currentKeyword);
                    }
                }
            });
        } catch (SecurityException ignored) {
            searchNearby(currentKeyword);
        }
    }

    private void applyUserLocation(double lat, double lng) {
        userLat = lat;
        userLng = lng;
        if (mapHost != null) {
            mapHost.setUserLocation(userLat, userLng);
            mapHost.moveCamera(userLat, userLng, 14.5f);
        }
        searchNearby(currentKeyword);
    }

    private void searchNearby(String keyword) {
        if (!isAdded()) return;
        selectedPosition = -1;
        llSkeleton.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);
        rvPlaces.setVisibility(View.GONE);
        GoogleMapsRestClient.fetchNearbyPlaces(userLat, userLng, selectedRadiusKm, keyword, (places, offline) -> {
            if (!isAdded()) return;
            llSkeleton.setVisibility(View.GONE);
            tvOfflineBanner.setVisibility(offline ? View.VISIBLE : View.GONE);
            if (places.isEmpty()) {
                tvEmpty.setVisibility(View.VISIBLE);
                rvPlaces.setVisibility(View.GONE);
            } else {
                tvEmpty.setVisibility(View.GONE);
                rvPlaces.setVisibility(View.VISIBLE);
            }
            renderMarkers(places);
            adapter.submitList(places);
        });
    }

    private void renderMarkers(List<NearbyPlace> places) {
        if (mapHost == null) return;
        List<HybridMapHost.MapPin> pins = new ArrayList<>();
        for (int i = 0; i < places.size(); i++) {
            NearbyPlace p = places.get(i);
            String sub = p.distanceKm + " km" + (p.isOpen != null
                    ? (" · " + getString(p.isOpen ? R.string.open_now : R.string.closed_now)) : "");
            pins.add(new HybridMapHost.MapPin(p.lat, p.lng, (i + 1) + ". " + p.name, sub, i == 0));
        }
        mapHost.showPins(pins);
    }

    private class NearbyAdapter extends ListAdapter<NearbyPlace, PlaceVH> {
        protected NearbyAdapter() {
            super(new DiffUtil.ItemCallback<NearbyPlace>() {
                @Override
                public boolean areItemsTheSame(@NonNull NearbyPlace a, @NonNull NearbyPlace b) {
                    return Objects.equals(a.placeId, b.placeId) && Objects.equals(a.name, b.name);
                }

                @Override
                public boolean areContentsTheSame(@NonNull NearbyPlace a, @NonNull NearbyPlace b) {
                    return a.lat == b.lat && a.lng == b.lng && a.distanceKm == b.distanceKm
                            && Objects.equals(a.isOpen, b.isOpen);
                }
            });
        }

        @NonNull
        @Override
        public PlaceVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new PlaceVH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_nearby_place, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull PlaceVH h, int pos) {
            NearbyPlace p = getItem(pos);
            h.tvName.setText("#" + (pos + 1) + " " + p.name);
            h.tvAddr.setText(p.address);
            h.tvDist.setText(p.distanceKm + " km · " + getString(R.string.min_walk_fmt, p.walkMins));
            h.tvRating.setText(p.rating > 0 ? String.valueOf(p.rating) : "4.5");

            if (p.isOpen != null) {
                h.tvBadge.setVisibility(View.VISIBLE);
                h.tvBadge.setText(getString(p.isOpen ? R.string.open_now : R.string.closed_now));
                h.tvBadge.setTextColor(ContextCompat.getColor(requireContext(),
                        p.isOpen ? R.color.success_green : R.color.sos_red));
            } else {
                h.tvBadge.setVisibility(View.GONE);
            }

            boolean selected = pos == selectedPosition;
            h.card.setStrokeColor(ContextCompat.getColor(requireContext(),
                    selected ? R.color.brand_gold : R.color.outline_subtle));
            h.card.setStrokeWidth(selected ? 4 : 2);

            String photoUrl = GoogleMapsRestClient.buildPhotoUrl(p.photoReference);
            if (photoUrl != null) {
                Glide.with(h.itemView).load(photoUrl).placeholder(R.drawable.app_logo).into(h.ivPhoto);
            } else {
                h.ivPhoto.setImageResource(R.drawable.app_logo);
            }

            h.card.setOnClickListener(v -> {
                int clickedPos = h.getBindingAdapterPosition();
                if (clickedPos == RecyclerView.NO_POSITION) return;
                int prev = selectedPosition;
                selectedPosition = clickedPos;
                if (prev >= 0) notifyItemChanged(prev);
                notifyItemChanged(clickedPos);
                if (mapHost != null) mapHost.focusPin(clickedPos);
                if (sheetBehavior.getState() == BottomSheetBehavior.STATE_EXPANDED) {
                    sheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
                }
            });

            h.btnDir.setOnClickListener(v -> {
                Uri u = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" + p.lat + "," + p.lng);
                startActivity(new Intent(Intent.ACTION_VIEW, u));
            });

            h.btnPlan.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) {
                    String dest = (p.address != null && !p.address.isEmpty()) ? (p.name + ", " + p.address) : p.name;
                    ((MainActivity) getActivity()).openPlanWithArgs(
                            "My Current Location", userLat, userLng,
                            dest, p.lat, p.lng);
                }
            });
        }
    }

    static class PlaceVH extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final ImageView ivPhoto;
        final TextView tvName, tvRating, tvBadge, tvAddr, tvDist;
        final MaterialButton btnDir, btnPlan;

        PlaceVH(@NonNull View v) {
            super(v);
            card = v.findViewById(R.id.cardNearbyPlace);
            ivPhoto = v.findViewById(R.id.ivNearbyPhoto);
            tvName = v.findViewById(R.id.tvNearbyName);
            tvRating = v.findViewById(R.id.tvNearbyRatingPill);
            tvBadge = v.findViewById(R.id.tvNearbyOpenBadge);
            tvAddr = v.findViewById(R.id.tvNearbyAddr);
            tvDist = v.findViewById(R.id.tvNearbyDist);
            btnDir = v.findViewById(R.id.btnNearbyDirections);
            btnPlan = v.findViewById(R.id.btnNearbyPlanRoute);
        }
    }
}
