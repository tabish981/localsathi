package com.localsathi.app.ui;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.RatingBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputLayout;
import com.localsathi.app.R;
import com.localsathi.app.data.LocalSathiDbHelper;
import com.localsathi.app.data.SessionManager;

public class FeedbackActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SessionManager session = new SessionManager(this);
        session.applySavedThemeMode();
        super.onCreate(savedInstanceState);
        WindowInsetsHelper.setupEdgeToEdge(this);
        setContentView(R.layout.activity_feedback);
        WindowInsetsHelper.applySystemBarPadding(findViewById(android.R.id.content));

        ImageButton btnBack = findViewById(R.id.btnBackFeedback);
        RatingBar rb = findViewById(R.id.rbFeedback);
        EditText etProb = findViewById(R.id.etFbProblem);
        EditText etSug = findViewById(R.id.etFbSuggestion);
        TextInputLayout tilSug = findViewById(R.id.tilFbSuggestion);
        Button btnSubmit = findViewById(R.id.btnSubmitFeedback);

        btnBack.setOnClickListener(v -> finish());

        LocalSathiDbHelper db = LocalSathiDbHelper.getInstance(this);

        btnSubmit.setOnClickListener(v -> {
            tilSug.setError(null);
            String p = etProb.getText() != null ? etProb.getText().toString().trim() : "";
            String s = etSug.getText() != null ? etSug.getText().toString().trim() : "";
            if (p.isEmpty() && s.isEmpty()) {
                tilSug.setError(getString(R.string.err_required));
                return;
            }
            db.addFeedback(session.getActiveUserId(), session.getUserName(), Math.max(1, (int) rb.getRating()), p, s);
            Toast.makeText(this, R.string.thank_you_feedback, Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}
