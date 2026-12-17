package com.localsathi.app.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.material.card.MaterialCardView;
import com.localsathi.app.R;
import com.localsathi.app.data.SessionManager;

public class HelplineFragment extends Fragment {

    private FusedLocationProviderClient fusedClient;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_helpline, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        fusedClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        v.findViewById(R.id.btnSosBack).setOnClickListener(x ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());

        v.findViewById(R.id.btnCall112).setOnClickListener(x -> dialNumber("112"));
        v.findViewById(R.id.btnShareWhatsappSos).setOnClickListener(x -> shareLocationOnWhatsApp());
        v.findViewById(R.id.btnNearPolice).setOnClickListener(x -> openNearby("police station"));
        v.findViewById(R.id.btnNearHospital).setOnClickListener(x -> openNearby("hospital emergency"));
        v.findViewById(R.id.btnNearStation).setOnClickListener(x -> openNearby("railway metro station"));

        buildHelplineGrid(v.findViewById(R.id.llEmergencyDials));
        buildExpandableTips(v.findViewById(R.id.llScamTips));
    }

    private void dialNumber(String number) {
        Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + number));
        startActivity(dial);
    }

    private void buildHelplineGrid(LinearLayout container) {
        container.removeAllViews();
        int[] labels = {
                R.string.helpline_police, R.string.helpline_ambulance,
                R.string.helpline_women, R.string.helpline_railway,
                R.string.helpline_coastal, R.string.helpline_tourism
        };
        String[] numbers = {"100", "108", "1091", "139", "1916", "1800-123-456"};

        for (int i = 0; i < numbers.length; i += 2) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.setMargins(0, 0, 0, 20);
            row.setLayoutParams(rlp);

            row.addView(makeDialCard(getString(labels[i]), numbers[i]));
            View spacer = new View(requireContext());
            spacer.setLayoutParams(new LinearLayout.LayoutParams(20, 1));
            row.addView(spacer);
            row.addView(makeDialCard(getString(labels[i + 1]), numbers[i + 1]));
            container.addView(row);
        }
    }

    private MaterialCardView makeDialCard(String title, String number) {
        MaterialCardView card = new MaterialCardView(requireContext());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        card.setLayoutParams(lp);
        card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface_card));
        card.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.outline_subtle));
        card.setStrokeWidth(2);
        card.setRadius(getResources().getDimension(R.dimen.radius_card));
        card.setMinimumHeight((int) (76 * getResources().getDisplayMetrics().density));
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(v -> dialNumber(number));

        LinearLayout inner = new LinearLayout(requireContext());
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(28, 24, 28, 24);

        LinearLayout top = new LinearLayout(requireContext());
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(android.view.Gravity.CENTER_VERTICAL);

        ImageView iv = new ImageView(requireContext());
        int sz = (int) (20 * getResources().getDisplayMetrics().density);
        iv.setLayoutParams(new LinearLayout.LayoutParams(sz, sz));
        iv.setImageResource(R.drawable.ic_phone);
        iv.setColorFilter(ContextCompat.getColor(requireContext(), R.color.sos_red));
        top.addView(iv);

        TextView tvNum = new TextView(requireContext());
        tvNum.setText(number);
        tvNum.setTextSize(16f);
        tvNum.setTypeface(null, android.graphics.Typeface.BOLD);
        tvNum.setTextColor(ContextCompat.getColor(requireContext(), R.color.sos_red));
        tvNum.setPadding(16, 0, 0, 0);
        top.addView(tvNum);

        TextView tvLabel = new TextView(requireContext());
        tvLabel.setText(title);
        tvLabel.setTextSize(13f);
        tvLabel.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        tvLabel.setPadding(0, 10, 0, 0);

        inner.addView(top);
        inner.addView(tvLabel);
        card.addView(inner);
        return card;
    }

    private void buildExpandableTips(LinearLayout container) {
        container.removeAllViews();
        int[][] tips = {
                {R.string.scam_taxi_title, R.string.scam_taxi_body},
                {R.string.scam_auto_title, R.string.scam_auto_body},
                {R.string.scam_night_title, R.string.scam_night_body},
                {R.string.scam_rail_title, R.string.scam_rail_body}
        };

        for (int i = 0; i < tips.length; i++) {
            int titleRes = tips[i][0];
            int bodyRes = tips[i][1];
            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, 18);
            card.setLayoutParams(lp);
            card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface_subtle));
            card.setRadius(getResources().getDimension(R.dimen.radius_chip));
            card.setStrokeWidth(0);
            card.setClickable(true);
            card.setFocusable(true);

            LinearLayout box = new LinearLayout(requireContext());
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(32, 24, 32, 24);
            box.setMinimumHeight((int) (48 * getResources().getDisplayMetrics().density));

            LinearLayout header = new LinearLayout(requireContext());
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(android.view.Gravity.CENTER_VERTICAL);

            ImageView shield = new ImageView(requireContext());
            int sz = (int) (20 * getResources().getDisplayMetrics().density);
            shield.setLayoutParams(new LinearLayout.LayoutParams(sz, sz));
            shield.setImageResource(R.drawable.ic_shield);
            shield.setColorFilter(ContextCompat.getColor(requireContext(), R.color.accent_gold_on_surface));
            header.addView(shield);

            TextView tvTitle = new TextView(requireContext());
            tvTitle.setText(titleRes);
            tvTitle.setTextSize(14f);
            tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
            tvTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tlp.setMargins(20, 0, 12, 0);
            tvTitle.setLayoutParams(tlp);
            header.addView(tvTitle);

            ImageView chev = new ImageView(requireContext());
            chev.setLayoutParams(new LinearLayout.LayoutParams(sz, sz));
            chev.setImageResource(R.drawable.ic_chevron_right);
            chev.setColorFilter(ContextCompat.getColor(requireContext(), R.color.text_muted));
            header.addView(chev);

            TextView tvBody = new TextView(requireContext());
            tvBody.setText(bodyRes);
            tvBody.setTextSize(13f);
            tvBody.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            tvBody.setPadding(0, 14, 0, 0);
            tvBody.setVisibility(i == 0 ? View.VISIBLE : View.GONE);
            chev.setRotation(i == 0 ? 90f : 0f);

            card.setOnClickListener(v -> {
                boolean show = tvBody.getVisibility() != View.VISIBLE;
                tvBody.setVisibility(show ? View.VISIBLE : View.GONE);
                chev.animate().rotation(show ? 90f : 0f).setDuration(150).start();
            });

            box.addView(header);
            box.addView(tvBody);
            card.addView(box);
            container.addView(card);
        }
    }

    private void openNearby(String query) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).openNearbyWithQuery(query);
        }
    }

    private void shareLocationOnWhatsApp() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(requireContext(), R.string.grant_loc_gps, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            fusedClient.getLastLocation().addOnSuccessListener(loc -> {
                if (!isAdded()) return;
                if (loc != null) {
                    launchWhatsAppIntent(loc.getLatitude(), loc.getLongitude());
                } else {
                    try {
                        fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                                .addOnSuccessListener(fresh -> {
                                    if (!isAdded()) return;
                                    if (fresh != null) {
                                        launchWhatsAppIntent(fresh.getLatitude(), fresh.getLongitude());
                                    } else {
                                        Toast.makeText(requireContext(), R.string.gps_not_ready, Toast.LENGTH_SHORT).show();
                                    }
                                });
                    } catch (SecurityException ignored) {}
                }
            });
        } catch (SecurityException ignored) {}
    }

    private void launchWhatsAppIntent(double lat, double lng) {
        String userName = new SessionManager(requireContext()).getUserName();
        String msg = "SOS / Live Location from " + userName + " via LocalSathi:\n"
                + "https://maps.google.com/?q=" + lat + "," + lng;
        Uri wa = Uri.parse("https://wa.me/?text=" + Uri.encode(msg));
        startActivity(new Intent(Intent.ACTION_VIEW, wa));
    }
}
