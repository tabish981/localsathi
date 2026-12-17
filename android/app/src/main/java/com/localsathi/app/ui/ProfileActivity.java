package com.localsathi.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.card.MaterialCardView;
import com.localsathi.app.R;
import com.localsathi.app.data.LocalSathiDbHelper;
import com.localsathi.app.data.SessionManager;
import com.localsathi.app.model.User;

import java.util.List;

public class ProfileActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SessionManager session = new SessionManager(this);
        session.applySavedThemeMode();
        super.onCreate(savedInstanceState);
        WindowInsetsHelper.setupEdgeToEdge(this);
        setContentView(R.layout.activity_profile);
        WindowInsetsHelper.applySystemBarPadding(findViewById(android.R.id.content));

        LocalSathiDbHelper db = LocalSathiDbHelper.getInstance(this);
        long uid = session.getActiveUserId();

        ImageButton btnBack = findViewById(R.id.btnBackProfile);
        TextView tvAvatar = findViewById(R.id.tvProfileAvatar);
        TextView tvStats = findViewById(R.id.tvProfileStats);
        TextView tvStatTrips = findViewById(R.id.tvStatTripsCount);
        TextView tvStatFavs = findViewById(R.id.tvStatFavsCount);
        TextView tvStatBadges = findViewById(R.id.tvStatBadgesCount);
        LinearLayout llBadgesGrid = findViewById(R.id.llBadgesGrid);

        EditText etName = findViewById(R.id.etProfName);
        EditText etPhone = findViewById(R.id.etProfPhone);
        EditText etDob = findViewById(R.id.etProfDob);
        EditText etBio = findViewById(R.id.etProfBio);
        Button btnSave = findViewById(R.id.btnSaveProfile);
        TextView tvBadges = findViewById(R.id.tvBadgesList);

        btnBack.setOnClickListener(v -> finish());

        String name = session.getUserName();
        tvAvatar.setText((name != null && !name.trim().isEmpty())
                ? String.valueOf(Character.toUpperCase(name.trim().charAt(0))) : "E");

        int tripCount = db.getTrips(uid).size();
        List<String> favs = db.getFavorites(uid);
        List<String> badges = db.getBadgeSummaries(uid);

        tvStatTrips.setText(String.valueOf(tripCount));
        tvStatFavs.setText(String.valueOf(favs.size()));
        tvStatBadges.setText(String.valueOf(badges.size()));
        tvStats.setText(session.isLoggedIn() ? name : getString(R.string.guest_explorer));

        renderBadgeGrid(llBadgesGrid, tripCount >= 1, favs.size() >= 3, !badges.isEmpty());

        if (!badges.isEmpty()) {
            tvBadges.setText(String.join("\n", badges)
                    + (favs.isEmpty() ? "" : "\n\nFavorites: " + String.join(", ", favs)));
        } else if (!favs.isEmpty()) {
            tvBadges.setText(getString(R.string.favorites_label) + " (" + favs.size() + "): "
                    + String.join(", ", favs) + "\n" + getString(R.string.badge_hint));
        }

        if (session.isLoggedIn()) {
            User u = db.getUserById(uid);
            if (u != null) {
                etName.setText(u.name);
                etPhone.setText(u.phone);
                etDob.setText(u.dob);
                etBio.setText(u.bio);
            }
            btnSave.setOnClickListener(v -> {
                String n = etName.getText() != null ? etName.getText().toString().trim() : "";
                if (n.isEmpty()) {
                    Toast.makeText(this, R.string.err_required, Toast.LENGTH_SHORT).show();
                    return;
                }
                db.updateProfile(uid, n,
                        etPhone.getText() != null ? etPhone.getText().toString().trim() : "",
                        etDob.getText() != null ? etDob.getText().toString().trim() : "",
                        u != null ? u.gender : "other",
                        etBio.getText() != null ? etBio.getText().toString().trim() : "");
                User updated = db.getUserById(uid);
                if (updated != null) session.saveUserSession(updated);
                tvAvatar.setText(String.valueOf(Character.toUpperCase(n.charAt(0))));
                Toast.makeText(this, R.string.profile_updated, Toast.LENGTH_SHORT).show();
            });
        } else {
            etName.setText(R.string.guest_explorer);
            btnSave.setText(R.string.login);
            btnSave.setOnClickListener(v -> startActivity(new Intent(this, LoginActivity.class)));
        }
    }

    private void renderBadgeGrid(LinearLayout container, boolean hasTrip, boolean hasFavExplorer, boolean hasBadge) {
        container.removeAllViews();
        String[] titles = {"First Route", "Explorer", "VIP Local"};
        boolean[] unlocked = {hasTrip, hasFavExplorer, hasBadge};
        int[] icons = {R.drawable.ic_plan, R.drawable.ic_star, R.drawable.ic_shield};

        for (int i = 0; i < 3; i++) {
            MaterialCardView card = new MaterialCardView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i < 2) lp.setMargins(0, 0, 14, 0);
            card.setLayoutParams(lp);
            card.setRadius(getResources().getDimension(R.dimen.radius_chip));
            card.setCardBackgroundColor(ContextCompat.getColor(this,
                    unlocked[i] ? R.color.surface_hero : R.color.surface_subtle));
            card.setStrokeWidth(2);
            card.setStrokeColor(ContextCompat.getColor(this,
                    unlocked[i] ? R.color.brand_gold : R.color.outline_subtle));
            card.setAlpha(unlocked[i] ? 1.0f : 0.55f);

            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setGravity(Gravity.CENTER);
            box.setPadding(16, 20, 16, 20);

            ImageView iv = new ImageView(this);
            int sz = (int) (24 * getResources().getDisplayMetrics().density);
            iv.setLayoutParams(new LinearLayout.LayoutParams(sz, sz));
            iv.setImageResource(unlocked[i] ? icons[i] : R.drawable.ic_lock);
            iv.setColorFilter(ContextCompat.getColor(this,
                    unlocked[i] ? R.color.accent_gold_on_surface : R.color.text_muted));

            TextView tv = new TextView(this);
            tv.setText(titles[i]);
            tv.setTextSize(12f);
            tv.setGravity(Gravity.CENTER);
            tv.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            tv.setPadding(0, 8, 0, 0);

            box.addView(iv);
            box.addView(tv);
            card.addView(box);
            container.addView(card);
        }
    }
}
