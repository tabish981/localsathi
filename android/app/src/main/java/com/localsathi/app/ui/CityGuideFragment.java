package com.localsathi.app.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.localsathi.app.R;
import com.localsathi.app.data.LocalSathiDbHelper;
import com.localsathi.app.data.MumbaiPlacesData;
import com.localsathi.app.data.SessionManager;
import com.localsathi.app.model.CityPlace;
import com.localsathi.app.model.ReviewItem;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public class CityGuideFragment extends Fragment {

    private String selectedRegion = "All";
    private String selectedCategory = "All";
    private boolean favOnly = false;
    private String searchQuery = "";

    private RecyclerView rvPlaces;
    private TextView tvEmpty;
    private EditText etSearch;
    private ChipGroup llRegions, llCategories;
    private LocalSathiDbHelper db;
    private SessionManager session;
    private long userId;
    private CityPlaceAdapter adapter;
    private Set<String> currentFavs = new HashSet<>();
    private final Set<String> expandedAdvisories = new HashSet<>();

    private final String[] REGIONS = {"All", "South", "Central", "West", "North"};
    private final String[] CATEGORIES = {"All", "Beaches", "Heritage", "Temples", "Markets", "Nature & Parks", "Culture & Hangouts"};

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_city_guide, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);

        db = LocalSathiDbHelper.getInstance(requireContext());
        session = new SessionManager(requireContext());
        userId = session.getActiveUserId();

        etSearch = v.findViewById(R.id.etGuideSearch);
        tvEmpty = v.findViewById(R.id.tvGuideEmpty);
        Chip btnFavOnly = v.findViewById(R.id.btnGuideFavOnly);
        llRegions = v.findViewById(R.id.llRegionChips);
        llCategories = v.findViewById(R.id.llCategoryChips);
        rvPlaces = v.findViewById(R.id.rvCityPlaces);
        rvPlaces.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new CityPlaceAdapter();
        rvPlaces.setAdapter(adapter);

        rvPlaces.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).setFabExtended(dy <= 0);
                }
            }
        });

        if (getArguments() != null && getArguments().containsKey("search_query")) {
            searchQuery = getArguments().getString("search_query", "");
            etSearch.setText(searchQuery);
        }

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString();
                refreshGrid();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnFavOnly.setOnCheckedChangeListener((buttonView, isChecked) -> {
            favOnly = isChecked;
            btnFavOnly.setChipIconResource(isChecked ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);
            refreshGrid();
        });

        buildFilterChips();
        refreshGrid();
    }

    public void applyExternalQuery(String query) {
        if (!isAdded()) return;
        searchQuery = query != null ? query : "";
        etSearch.setText(searchQuery);
        refreshGrid();
    }

    private String regionLabel(String key) {
        switch (key) {
            case "South": return getString(R.string.region_south);
            case "Central": return getString(R.string.region_central);
            case "West": return getString(R.string.region_west);
            case "North": return getString(R.string.region_north);
            default: return getString(R.string.region_all);
        }
    }

    private String categoryLabel(String key) {
        switch (key) {
            case "Beaches": return getString(R.string.cat_beaches);
            case "Heritage": return getString(R.string.cat_heritage);
            case "Temples": return getString(R.string.cat_temples);
            case "Markets": return getString(R.string.cat_markets);
            case "Nature & Parks": return getString(R.string.cat_nature);
            case "Culture & Hangouts": return getString(R.string.cat_culture);
            default: return getString(R.string.cat_all);
        }
    }

    private void buildFilterChips() {
        llRegions.removeAllViews();
        for (String reg : REGIONS) {
            Chip chip = makeChip(regionLabel(reg), reg.equals(selectedRegion));
            chip.setOnClickListener(v -> {
                selectedRegion = reg;
                refreshGrid();
            });
            llRegions.addView(chip);
        }

        llCategories.removeAllViews();
        for (String cat : CATEGORIES) {
            Chip chip = makeChip(categoryLabel(cat), cat.equals(selectedCategory));
            chip.setOnClickListener(v -> {
                selectedCategory = cat;
                refreshGrid();
            });
            llCategories.addView(chip);
        }
    }

    private Chip makeChip(String text, boolean checked) {
        Chip chip = new Chip(requireContext(), null, com.google.android.material.R.attr.chipStyle);
        chip.setText(text);
        chip.setCheckable(true);
        chip.setChecked(checked);
        chip.setEnsureMinTouchTargetSize(true);
        chip.setChipCornerRadiusResource(R.dimen.radius_chip);
        chip.setChipBackgroundColorResource(R.color.chip_bg_selector);
        chip.setTextColor(ContextCompat.getColorStateList(requireContext(), R.color.chip_text_selector));
        chip.setChipStrokeColorResource(R.color.outline_subtle);
        chip.setChipStrokeWidth(2f);
        chip.setCheckedIconVisible(false);
        return chip;
    }

    private void refreshGrid() {
        currentFavs = new HashSet<>(db.getFavorites(userId));
        List<CityPlace> filtered = new ArrayList<>();
        String qLow = searchQuery.trim().toLowerCase(Locale.ROOT);

        for (CityPlace p : MumbaiPlacesData.getAllPlaces()) {
            if (!"All".equals(selectedRegion) && !p.region.equalsIgnoreCase(selectedRegion)) continue;
            if (!"All".equals(selectedCategory) && !p.category.equalsIgnoreCase(selectedCategory)) continue;
            if (favOnly && !currentFavs.contains(p.key)) continue;
            if (!qLow.isEmpty()) {
                boolean match = p.title.toLowerCase(Locale.ROOT).contains(qLow)
                        || p.region.toLowerCase(Locale.ROOT).contains(qLow)
                        || p.nearestStation.toLowerCase(Locale.ROOT).contains(qLow);
                if (!match) continue;
            }
            filtered.add(p);
        }

        tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.submitList(filtered);
        adapter.notifyDataSetChanged();
    }

    private void showReviewsBottomSheet(CityPlace p) {
        List<ReviewItem> list = db.getReviews(p.key);
        if (list.isEmpty()) list = db.getReviews("general_mumbai");

        StringBuilder sb = new StringBuilder();
        for (ReviewItem r : list) {
            sb.append("★ ").append(r.rating).append("  ").append(r.userName)
                    .append(": ").append(r.comment).append("\n\n");
        }

        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View sheet = LayoutInflater.from(requireContext()).inflate(R.layout.fragment_reviews_sheet, null);
        dialog.setContentView(sheet);

        TextView tvTitle = sheet.findViewById(R.id.tvReviewsSheetTitle);
        TextView tvList = sheet.findViewById(R.id.tvReviewsSheetList);
        RatingBar rb = sheet.findViewById(R.id.rbReviewsSheet);
        EditText etComment = sheet.findViewById(R.id.etReviewsSheetComment);

        tvTitle.setText(getString(R.string.community_reviews_title) + " · " + p.title);
        tvList.setText(sb.toString().trim());

        sheet.findViewById(R.id.btnReviewsSheetClose).setOnClickListener(v -> dialog.dismiss());
        sheet.findViewById(R.id.btnReviewsSheetPost).setOnClickListener(v -> {
            String txt = etComment.getText() != null ? etComment.getText().toString().trim() : "";
            if (!txt.isEmpty()) {
                db.addReview(p.key, p.title, session.getUserName(), (int) rb.getRating(), txt);
                Toast.makeText(requireContext(), R.string.review_posted, Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            }
        });
        dialog.show();
    }

    private class CityPlaceAdapter extends ListAdapter<CityPlace, CityVH> {
        protected CityPlaceAdapter() {
            super(new DiffUtil.ItemCallback<CityPlace>() {
                @Override
                public boolean areItemsTheSame(@NonNull CityPlace a, @NonNull CityPlace b) {
                    return Objects.equals(a.key, b.key);
                }

                @Override
                public boolean areContentsTheSame(@NonNull CityPlace a, @NonNull CityPlace b) {
                    return Objects.equals(a.title, b.title) && Objects.equals(a.region, b.region);
                }
            });
        }

        @NonNull
        @Override
        public CityVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new CityVH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_city_place, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull CityVH h, int pos) {
            CityPlace p = getItem(pos);
            boolean isFav = currentFavs.contains(p.key);
            h.ivImage.setImageResource(p.drawableResId);
            h.tvRegion.setText(p.region.toUpperCase(Locale.ROOT));
            h.tvCat.setText(p.category);
            h.btnFav.setImageResource(isFav ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);
            h.btnFav.setColorFilter(ContextCompat.getColor(requireContext(),
                    isFav ? R.color.sos_red : R.color.white));
            h.tvTitle.setText(p.title);
            h.tvDesc.setText(p.description);
            h.chipTime.setText(p.bestTime);
            h.chipFee.setText(p.entryFee);
            h.chipStation.setText(p.nearestStation);

            boolean expanded = expandedAdvisories.contains(p.key);
            h.tvAdvisory.setText(p.advisory);
            h.tvAdvisory.setMaxLines(expanded ? 8 : 1);
            h.cardAdvisory.setOnClickListener(v -> {
                if (expandedAdvisories.contains(p.key)) expandedAdvisories.remove(p.key);
                else expandedAdvisories.add(p.key);
                notifyItemChanged(h.getBindingAdapterPosition());
            });

            h.btnFav.setOnClickListener(v -> {
                v.animate().scaleX(1.22f).scaleY(1.22f).setDuration(110).withEndAction(() ->
                        v.animate().scaleX(1f).scaleY(1f).setDuration(110).start()).start();
                boolean nowFav = db.toggleFavorite(userId, p.key);
                Toast.makeText(requireContext(),
                        nowFav ? R.string.added_fav : R.string.removed_fav, Toast.LENGTH_SHORT).show();
                refreshGrid();
            });

            h.btnPlan.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).openPlanWithArgs(null, null, null, p.title, p.lat, p.lng);
                }
            });

            h.btnDir.setOnClickListener(v -> {
                Uri u = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" + p.lat + "," + p.lng);
                startActivity(new Intent(Intent.ACTION_VIEW, u));
            });

            h.btnReview.setOnClickListener(v -> showReviewsBottomSheet(p));
        }
    }

    static class CityVH extends RecyclerView.ViewHolder {
        final ImageView ivImage;
        final TextView tvRegion, tvCat, tvTitle, tvDesc, tvAdvisory;
        final ImageButton btnFav;
        final Chip chipTime, chipFee, chipStation;
        final MaterialCardView cardAdvisory;
        final MaterialButton btnPlan, btnDir, btnReview;

        CityVH(@NonNull View v) {
            super(v);
            ivImage = v.findViewById(R.id.ivCityPlace);
            tvRegion = v.findViewById(R.id.tvCityRegionBadge);
            tvCat = v.findViewById(R.id.tvCityCatBadge);
            btnFav = v.findViewById(R.id.btnCityFav);
            tvTitle = v.findViewById(R.id.tvCityTitle);
            tvDesc = v.findViewById(R.id.tvCityDesc);
            chipTime = v.findViewById(R.id.chipMetaTime);
            chipFee = v.findViewById(R.id.chipMetaFee);
            chipStation = v.findViewById(R.id.chipMetaStation);
            cardAdvisory = v.findViewById(R.id.cardAdvisoryStrip);
            tvAdvisory = v.findViewById(R.id.tvCityAdvisory);
            btnPlan = v.findViewById(R.id.btnCityPlan);
            btnDir = v.findViewById(R.id.btnCityDirections);
            btnReview = v.findViewById(R.id.btnCityReview);
        }
    }
}
