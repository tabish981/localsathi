package com.localsathi.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputLayout;
import com.localsathi.app.R;
import com.localsathi.app.data.LocalSathiDbHelper;
import com.localsathi.app.data.SessionManager;
import com.localsathi.app.model.User;

public class SignupActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SessionManager session = new SessionManager(this);
        session.applySavedThemeMode();
        super.onCreate(savedInstanceState);
        WindowInsetsHelper.setupEdgeToEdge(this);
        setContentView(R.layout.activity_signup);
        WindowInsetsHelper.applySystemBarPadding(findViewById(android.R.id.content));

        TextInputLayout tilName = findViewById(R.id.tilSignupName);
        TextInputLayout tilUser = findViewById(R.id.tilSignupUsername);
        TextInputLayout tilEmail = findViewById(R.id.tilSignupEmail);
        TextInputLayout tilPass = findViewById(R.id.tilSignupPassword);
        EditText etName = findViewById(R.id.etSignupName);
        EditText etUser = findViewById(R.id.etSignupUsername);
        EditText etEmail = findViewById(R.id.etSignupEmail);
        EditText etPass = findViewById(R.id.etSignupPassword);
        Spinner spGender = findViewById(R.id.spSignupGender);
        Button btnSignup = findViewById(R.id.btnSignup);
        Button tvLogin = findViewById(R.id.tvGoLogin);

        String[] genders = {"male", "female", "other"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, genders);
        spGender.setAdapter(adapter);

        LocalSathiDbHelper db = LocalSathiDbHelper.getInstance(this);

        btnSignup.setOnClickListener(v -> {
            tilName.setError(null);
            tilUser.setError(null);
            tilEmail.setError(null);
            tilPass.setError(null);

            String name = etName.getText() != null ? etName.getText().toString().trim() : "";
            String username = etUser.getText() != null ? etUser.getText().toString().trim() : "";
            String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
            String pass = etPass.getText() != null ? etPass.getText().toString() : "";
            String gender = genders[spGender.getSelectedItemPosition()];

            if (name.isEmpty()) { tilName.setError(getString(R.string.err_required)); return; }
            if (username.isEmpty()) { tilUser.setError(getString(R.string.err_required)); return; }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                tilEmail.setError(getString(R.string.err_invalid_email));
                return;
            }
            if (pass.length() < 6) {
                tilPass.setError(getString(R.string.err_password_len));
                return;
            }

            btnSignup.setEnabled(false);
            User created = db.signup(name, username, email, pass, gender);
            if (created == null) {
                btnSignup.setEnabled(true);
                tilEmail.setError("Email or username already exists");
                return;
            }
            session.saveUserSession(created);
            Toast.makeText(this, "Account created!", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });

        tvLogin.setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }
}
