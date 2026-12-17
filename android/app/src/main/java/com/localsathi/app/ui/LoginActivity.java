package com.localsathi.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputLayout;
import com.localsathi.app.R;
import com.localsathi.app.data.LocalSathiDbHelper;
import com.localsathi.app.data.SessionManager;
import com.localsathi.app.model.User;

public class LoginActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SessionManager session = new SessionManager(this);
        session.applySavedThemeMode();
        super.onCreate(savedInstanceState);
        WindowInsetsHelper.setupEdgeToEdge(this);
        setContentView(R.layout.activity_login);
        WindowInsetsHelper.applySystemBarPadding(findViewById(android.R.id.content));

        TextInputLayout tilId = findViewById(R.id.tilLoginIdentifier);
        TextInputLayout tilPass = findViewById(R.id.tilLoginPassword);
        EditText etId = findViewById(R.id.etLoginIdentifier);
        EditText etPass = findViewById(R.id.etLoginPassword);
        Button btnLogin = findViewById(R.id.btnLogin);
        Button tvSignup = findViewById(R.id.tvGoSignup);
        Button tvGuest = findViewById(R.id.tvContinueGuest);

        LocalSathiDbHelper db = LocalSathiDbHelper.getInstance(this);

        btnLogin.setOnClickListener(v -> {
            tilId.setError(null);
            tilPass.setError(null);

            String id = etId.getText() != null ? etId.getText().toString().trim() : "";
            String pass = etPass.getText() != null ? etPass.getText().toString() : "";

            if (id.isEmpty()) {
                tilId.setError(getString(R.string.err_required));
                return;
            }
            if (pass.isEmpty()) {
                tilPass.setError(getString(R.string.err_required));
                return;
            }

            btnLogin.setEnabled(false);
            User u = db.login(id, pass);
            if (u == null) {
                btnLogin.setEnabled(true);
                tilPass.setError("Invalid credentials. Check or create an account.");
                return;
            }
            session.saveUserSession(u);
            Toast.makeText(this, "Welcome " + u.name + "!", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });

        tvSignup.setOnClickListener(v -> {
            startActivity(new Intent(this, SignupActivity.class));
            finish();
        });

        tvGuest.setOnClickListener(v -> {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
    }
}
