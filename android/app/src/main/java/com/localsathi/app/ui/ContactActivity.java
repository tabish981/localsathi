package com.localsathi.app.ui;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputLayout;
import com.localsathi.app.R;
import com.localsathi.app.data.LocalSathiDbHelper;
import com.localsathi.app.data.SessionManager;

public class ContactActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        new SessionManager(this).applySavedThemeMode();
        super.onCreate(savedInstanceState);
        WindowInsetsHelper.setupEdgeToEdge(this);
        setContentView(R.layout.activity_contact);
        WindowInsetsHelper.applySystemBarPadding(findViewById(android.R.id.content));

        ImageButton btnBack = findViewById(R.id.btnBackContact);
        TextInputLayout tilName = findViewById(R.id.tilContactName);
        TextInputLayout tilEmail = findViewById(R.id.tilContactEmail);
        TextInputLayout tilMsg = findViewById(R.id.tilContactMsg);
        EditText etName = findViewById(R.id.etContactName);
        EditText etEmail = findViewById(R.id.etContactEmail);
        EditText etSub = findViewById(R.id.etContactSubject);
        EditText etMsg = findViewById(R.id.etContactMsg);
        Button btnSend = findViewById(R.id.btnSendContact);

        btnBack.setOnClickListener(v -> finish());

        btnSend.setOnClickListener(v -> {
            tilName.setError(null);
            tilEmail.setError(null);
            tilMsg.setError(null);
            String n = etName.getText() != null ? etName.getText().toString().trim() : "";
            String e = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
            String s = etSub.getText() != null ? etSub.getText().toString().trim() : "";
            String m = etMsg.getText() != null ? etMsg.getText().toString().trim() : "";
            if (n.isEmpty()) { tilName.setError(getString(R.string.err_required)); return; }
            if (e.isEmpty()) { tilEmail.setError(getString(R.string.err_required)); return; }
            if (m.isEmpty()) { tilMsg.setError(getString(R.string.err_required)); return; }
            LocalSathiDbHelper.getInstance(this).saveContactMessage(n, e, s, m);
            Toast.makeText(this, R.string.message_saved, Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}
