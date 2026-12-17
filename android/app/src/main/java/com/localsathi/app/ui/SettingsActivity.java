package com.localsathi.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.localsathi.app.R;
import com.localsathi.app.data.LocalSathiDbHelper;
import com.localsathi.app.data.SessionManager;

public class SettingsActivity extends AppCompatActivity {

    private final String[] langLabels = {
            "English", "हिन्दी (Hindi)", "मराठी (Marathi)", "Español (Spanish)", "Deutsch (German)"
    };
    private final String[] langCodes = {"en", "hi", "mr", "es", "de"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SessionManager session = new SessionManager(this);
        session.applySavedThemeMode();
        super.onCreate(savedInstanceState);
        WindowInsetsHelper.setupEdgeToEdge(this);
        setContentView(R.layout.activity_settings);
        WindowInsetsHelper.applySystemBarPadding(findViewById(android.R.id.content));

        LocalSathiDbHelper db = LocalSathiDbHelper.getInstance(this);

        ImageButton btnBack = findViewById(R.id.btnBackSettings);
        TextView tvCurrentLang = findViewById(R.id.tvCurrentLanguage);
        TextView tvCurrentTheme = findViewById(R.id.tvCurrentTheme);
        Button btnTrips = findViewById(R.id.btnSettingsTrips);
        Button btnExpense = findViewById(R.id.btnSettingsExpense);
        Button btnFeedback = findViewById(R.id.btnSettingsFeedback);
        Button btnContact = findViewById(R.id.btnSettingsContact);
        Button btnChangePass = findViewById(R.id.btnChangePassword);
        Button btnLogout = findViewById(R.id.btnSettingsLogout);
        Button btnDelete = findViewById(R.id.btnDeleteAccount);

        btnBack.setOnClickListener(v -> finish());

        String curCode = session.getLanguageCode();
        int curLangIdx = 0;
        for (int i = 0; i < langCodes.length; i++) {
            if (langCodes[i].equals(curCode)) {
                curLangIdx = i;
                break;
            }
        }
        tvCurrentLang.setText(langLabels[curLangIdx]);

        final int selectedLangIdx = curLangIdx;
        findViewById(R.id.rowAppLanguage).setOnClickListener(v ->
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.select_language)
                        .setSingleChoiceItems(langLabels, selectedLangIdx, (dialog, which) -> {
                            String chosen = langCodes[which];
                            dialog.dismiss();
                            if (!chosen.equals(session.getLanguageCode())) {
                                session.setLanguageCode(chosen);
                                tvCurrentLang.setText(langLabels[which]);
                            }
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show());

        String[] themeLabels = {
                getString(R.string.theme_dark),
                getString(R.string.theme_light),
                getString(R.string.theme_system)
        };
        int curTheme = session.getThemeMode();
        tvCurrentTheme.setText(themeLabels[Math.max(0, Math.min(2, curTheme))]);

        findViewById(R.id.rowAppTheme).setOnClickListener(v ->
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.select_theme)
                        .setSingleChoiceItems(themeLabels, session.getThemeMode(), (dialog, which) -> {
                            dialog.dismiss();
                            tvCurrentTheme.setText(themeLabels[which]);
                            session.setThemeMode(which);
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show());

        btnTrips.setOnClickListener(v -> startActivity(new Intent(this, PreviousTripsActivity.class)));
        btnExpense.setOnClickListener(v -> startActivity(new Intent(this, ExpenseEstimatorActivity.class)));
        btnFeedback.setOnClickListener(v -> startActivity(new Intent(this, FeedbackActivity.class)));
        btnContact.setOnClickListener(v -> startActivity(new Intent(this, ContactActivity.class)));

        btnChangePass.setOnClickListener(v -> {
            if (!session.isLoggedIn()) {
                Toast.makeText(this, "Login first to change password", Toast.LENGTH_SHORT).show();
                return;
            }
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(48, 24, 48, 12);
            EditText etOld = new EditText(this);
            etOld.setHint("Current Password");
            EditText etNew = new EditText(this);
            etNew.setHint("New Password (min 6 chars)");
            box.addView(etOld);
            box.addView(etNew);

            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.change_password)
                    .setView(box)
                    .setPositiveButton(R.string.update, (d, w) -> {
                        String oldP = etOld.getText().toString();
                        String newP = etNew.getText().toString();
                        if (newP.length() < 6) {
                            Toast.makeText(this, R.string.err_password_len, Toast.LENGTH_SHORT).show();
                            return;
                        }
                        boolean ok = db.changePassword(session.getActiveUserId(), oldP, newP);
                        Toast.makeText(this, ok ? "Password updated!" : "Current password incorrect", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        });

        btnLogout.setText(session.isLoggedIn() ? getString(R.string.logout) : getString(R.string.login));
        btnLogout.setOnClickListener(v -> {
            if (session.isLoggedIn()) {
                session.logout();
            }
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        btnDelete.setOnClickListener(v -> {
            if (!session.isLoggedIn()) {
                Toast.makeText(this, "Not signed in", Toast.LENGTH_SHORT).show();
                return;
            }
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.delete_account)
                    .setMessage(R.string.delete_account_confirm)
                    .setPositiveButton(R.string.delete, (d, w) -> {
                        db.deleteAccount(session.getActiveUserId());
                        session.logout();
                        Intent intent = new Intent(this, SignupActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        });
    }
}
