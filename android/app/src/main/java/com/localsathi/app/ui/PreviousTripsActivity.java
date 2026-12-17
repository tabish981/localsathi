package com.localsathi.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.localsathi.app.R;
import com.localsathi.app.data.LocalSathiDbHelper;
import com.localsathi.app.data.SessionManager;
import com.localsathi.app.model.TripRecord;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class PreviousTripsActivity extends AppCompatActivity {

    private LocalSathiDbHelper db;
    private long userId;
    private RecyclerView rvTrips;
    private TextView tvTotal, tvMostUsed;
    private View tvEmpty;
    private TripAdapter tripAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        new SessionManager(this).applySavedThemeMode();
        super.onCreate(savedInstanceState);
        WindowInsetsHelper.setupEdgeToEdge(this);
        setContentView(R.layout.activity_previous_trips);
        WindowInsetsHelper.applySystemBarPadding(findViewById(android.R.id.content));

        db = LocalSathiDbHelper.getInstance(this);
        userId = new SessionManager(this).getActiveUserId();

        ImageButton btnBack = findViewById(R.id.btnBackTrips);
        Button btnClear = findViewById(R.id.btnClearTrips);
        rvTrips = findViewById(R.id.rvTrips);
        tvTotal = findViewById(R.id.tvTotalTrips);
        tvMostUsed = findViewById(R.id.tvMostUsedMode);
        tvEmpty = findViewById(R.id.tvEmptyTrips);

        rvTrips.setLayoutManager(new LinearLayoutManager(this));
        tripAdapter = new TripAdapter();
        rvTrips.setAdapter(tripAdapter);

        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh, @NonNull RecyclerView.ViewHolder t) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int dir) {
                int pos = vh.getBindingAdapterPosition();
                if (pos >= 0 && pos < tripAdapter.getCurrentList().size()) {
                    TripRecord rec = tripAdapter.getCurrentList().get(pos);
                    db.deleteTrip(rec.id);
                    loadTrips();
                    Snackbar.make(rvTrips, R.string.item_deleted, Snackbar.LENGTH_LONG)
                            .setAction(R.string.undo, v -> {
                                db.saveTrip(userId, rec.from, rec.to, rec.mode, rec.distance, rec.cost);
                                loadTrips();
                            }).show();
                }
            }
        }).attachToRecyclerView(rvTrips);

        btnBack.setOnClickListener(v -> finish());
        btnClear.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.clear_trip_history)
                .setMessage(R.string.clear_trips_confirm)
                .setPositiveButton(R.string.clear, (d, w) -> {
                    db.clearTrips(userId);
                    loadTrips();
                })
                .setNegativeButton(R.string.cancel, null)
                .show());

        loadTrips();
    }

    private void loadTrips() {
        List<TripRecord> trips = db.getTrips(userId);
        tvTotal.setText(String.valueOf(trips.size()));

        if (trips.isEmpty()) {
            tvMostUsed.setText("N/A");
            tvEmpty.setVisibility(View.VISIBLE);
            rvTrips.setVisibility(View.GONE);
            return;
        }

        tvEmpty.setVisibility(View.GONE);
        rvTrips.setVisibility(View.VISIBLE);

        Map<String, Integer> counts = new HashMap<>();
        String topMode = "Train";
        int maxCount = 0;
        for (TripRecord t : trips) {
            int c = counts.getOrDefault(t.mode, 0) + 1;
            counts.put(t.mode, c);
            if (c > maxCount) {
                maxCount = c;
                topMode = t.mode;
            }
        }
        tvMostUsed.setText(topMode);
        tripAdapter.submitList(trips);
    }

    private int iconForMode(String mode) {
        if ("Metro".equalsIgnoreCase(mode)) return R.drawable.ic_metro;
        if ("Bus".equalsIgnoreCase(mode)) return R.drawable.ic_bus;
        if ("Walk".equalsIgnoreCase(mode)) return R.drawable.ic_walk;
        if ("Taxi".equalsIgnoreCase(mode) || "Cab".equalsIgnoreCase(mode)) return R.drawable.ic_taxi;
        return R.drawable.ic_train;
    }

    private class TripAdapter extends ListAdapter<TripRecord, TripVH> {
        protected TripAdapter() {
            super(new DiffUtil.ItemCallback<TripRecord>() {
                @Override
                public boolean areItemsTheSame(@NonNull TripRecord a, @NonNull TripRecord b) {
                    return a.id == b.id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull TripRecord a, @NonNull TripRecord b) {
                    return Objects.equals(a.from, b.from) && Objects.equals(a.to, b.to)
                            && Objects.equals(a.mode, b.mode);
                }
            });
        }

        @NonNull
        @Override
        public TripVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_trip, parent, false);
            return new TripVH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull TripVH h, int pos) {
            TripRecord t = getItem(pos);
            h.ivMode.setImageResource(iconForMode(t.mode));
            h.tvRoute.setText(t.from + "  →  " + t.to);
            h.tvMeta.setText(t.mode + " · " + t.distance + " km · ₹" + t.cost);
            View.OnClickListener relaunch = v -> {
                Intent i = new Intent(PreviousTripsActivity.this, MainActivity.class);
                i.putExtra("open_tab", "plan");
                i.putExtra("from_query", t.from);
                i.putExtra("to_query", t.to);
                i.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(i);
                finish();
            };
            h.itemView.setOnClickListener(relaunch);
            h.btnPlanAgain.setOnClickListener(relaunch);
        }
    }

    static class TripVH extends RecyclerView.ViewHolder {
        final ImageView ivMode;
        final TextView tvRoute, tvMeta;
        final Button btnPlanAgain;

        TripVH(@NonNull View itemView) {
            super(itemView);
            ivMode = itemView.findViewById(R.id.ivTripModeIcon);
            tvRoute = itemView.findViewById(R.id.tvTripRoute);
            tvMeta = itemView.findViewById(R.id.tvTripMeta);
            btnPlanAgain = itemView.findViewById(R.id.btnTripPlanAgain);
        }
    }
}
