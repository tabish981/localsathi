package com.localsathi.app.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.localsathi.app.R;
import com.localsathi.app.data.LocalSathiDbHelper;
import com.localsathi.app.data.SessionManager;
import com.localsathi.app.model.NearbyPlace;
import com.localsathi.app.model.ReviewItem;
import com.localsathi.app.service.GoogleMapsRestClient;

import java.util.List;
import java.util.Objects;

public class SuggestionsActivity extends AppCompatActivity {

    private RecyclerView rvSuggestions;
    private ProgressBar pbLoading;
    private TextView tvBanner;
    private SessionManager session;
    private LocalSathiDbHelper db;
    private String budgetMode;
    private SuggestionAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        session = new SessionManager(this);
        session.applySavedThemeMode();
        super.onCreate(savedInstanceState);
        WindowInsetsHelper.setupEdgeToEdge(this);
        setContentView(R.layout.activity_suggestions);
        WindowInsetsHelper.applySystemBarPadding(findViewById(android.R.id.content));

        db = LocalSathiDbHelper.getInstance(this);
        budgetMode = session.getBudgetMode();

        ImageButton btnBack = findViewById(R.id.btnBackSuggestions);
        Button btnBudget = findViewById(R.id.btnOpenEstimatorFromSug);
        tvBanner = findViewById(R.id.tvBudgetBanner);
        pbLoading = findViewById(R.id.pbSugLoading);
        rvSuggestions = findViewById(R.id.rvSuggestions);
        rvSuggestions.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SuggestionAdapter();
        rvSuggestions.setAdapter(adapter);

        btnBack.setOnClickListener(v -> finish());
        btnBudget.setOnClickListener(v -> startActivity(new Intent(this, ExpenseEstimatorActivity.class)));

        findViewById(R.id.btnSugDining).setOnClickListener(v -> loadCategory("food"));
        findViewById(R.id.btnSugTransport).setOnClickListener(v -> loadCategory("transport"));
        findViewById(R.id.btnSugRelax).setOnClickListener(v -> loadCategory("places"));
        findViewById(R.id.btnSugStay).setOnClickListener(v -> loadCategory("stay"));

        updateBanner();
        loadCategory("food");
    }

    @Override
    protected void onResume() {
        super.onResume();
        budgetMode = session.getBudgetMode();
        updateBanner();
    }

    private void updateBanner() {
        String modeLabel = getString("premium".equals(budgetMode) ? R.string.premium : R.string.comfort);
        tvBanner.setText(getString(R.string.budget_short) + ": " + modeLabel);
    }

    private String getKeyword(String type) {
        boolean prem = "premium".equals(budgetMode);
        switch (type) {
            case "food": return prem ? "fine dining restaurant" : "street foods";
            case "transport": return prem ? "car rental" : "public transport";
            case "stay": return prem ? "luxury hotel" : "hostel";
            default: return prem ? "shopping malls" : "free places to visit";
        }
    }

    private void loadCategory(String type) {
        pbLoading.setVisibility(View.VISIBLE);
        GoogleMapsRestClient.fetchNearbyPlaces(19.076, 72.8777, 10, getKeyword(type), (places, offline) -> {
            pbLoading.setVisibility(View.GONE);
            adapter.submitList(places);
        });
    }

    private void showPlaceReviewsBottomSheet(NearbyPlace p) {
        List<ReviewItem> revs = db.getReviews(p.placeId);
        StringBuilder sb = new StringBuilder();
        if (revs.isEmpty()) {
            sb.append("No local reviews yet. Be the first to add one!\n");
        } else {
            for (ReviewItem r : revs) {
                sb.append("★ ").append(r.rating).append("  ").append(r.userName).append(": ")
                        .append(r.comment).append("\n\n");
            }
        }

        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View sheet = LayoutInflater.from(this).inflate(R.layout.fragment_reviews_sheet, null);
        dialog.setContentView(sheet);

        TextView tvTitle = sheet.findViewById(R.id.tvReviewsSheetTitle);
        TextView tvList = sheet.findViewById(R.id.tvReviewsSheetList);
        RatingBar rb = sheet.findViewById(R.id.rbReviewsSheet);
        EditText etComment = sheet.findViewById(R.id.etReviewsSheetComment);

        tvTitle.setText(getString(R.string.reviews) + " · " + p.name);
        tvList.setText(sb.toString().trim());
        sheet.findViewById(R.id.btnReviewsSheetClose).setOnClickListener(v -> dialog.dismiss());
        sheet.findViewById(R.id.btnReviewsSheetPost).setOnClickListener(v -> {
            String c = etComment.getText() != null ? etComment.getText().toString().trim() : "";
            if (!c.isEmpty()) {
                db.addReview(p.placeId, p.name, session.getUserName(), (int) rb.getRating(), c);
                Toast.makeText(this, R.string.review_posted, Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            }
        });
        dialog.show();
    }

    private class SuggestionAdapter extends ListAdapter<NearbyPlace, SugVH> {
        protected SuggestionAdapter() {
            super(new DiffUtil.ItemCallback<NearbyPlace>() {
                @Override
                public boolean areItemsTheSame(@NonNull NearbyPlace a, @NonNull NearbyPlace b) {
                    return Objects.equals(a.placeId, b.placeId) && Objects.equals(a.name, b.name);
                }

                @Override
                public boolean areContentsTheSame(@NonNull NearbyPlace a, @NonNull NearbyPlace b) {
                    return a.distanceKm == b.distanceKm && a.rating == b.rating;
                }
            });
        }

        @NonNull
        @Override
        public SugVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new SugVH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_suggestion, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull SugVH h, int pos) {
            NearbyPlace p = getItem(pos);
            h.tvTitle.setText(p.name);
            h.tvAddr.setText(p.address);
            h.tvMeta.setText((p.rating > 0 ? p.rating : "4.5") + " · " + p.distanceKm + " km");
            h.btnMap.setOnClickListener(v -> {
                Uri u = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + p.lat + "," + p.lng);
                startActivity(new Intent(Intent.ACTION_VIEW, u));
            });
            h.btnReviews.setOnClickListener(v -> showPlaceReviewsBottomSheet(p));
        }
    }

    static class SugVH extends RecyclerView.ViewHolder {
        final TextView tvTitle, tvAddr, tvMeta;
        final Button btnReviews, btnMap;

        SugVH(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvSugTitle);
            tvAddr = itemView.findViewById(R.id.tvSugAddress);
            tvMeta = itemView.findViewById(R.id.tvSugMeta);
            btnReviews = itemView.findViewById(R.id.btnSugReviews);
            btnMap = itemView.findViewById(R.id.btnSugMap);
        }
    }
}
