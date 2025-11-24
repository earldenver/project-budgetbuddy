package com.example.budgetbuddy;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.budgetbuddy.databinding.ActivityRegisterBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;
    private FirebaseAuth firebaseAuth;
    private DatabaseReference usersRef;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> onBackPressed());

        firebaseAuth = FirebaseAuth.getInstance();
        usersRef = FirebaseDatabase.getInstance().getReference("users");

        binding.buttonRegister.setOnClickListener(v -> attemptRegister());
    }

    private void attemptRegister() {
        clearErrors();
        String name = getValue(binding.inputFullName.getText());
        String email = getValue(binding.inputEmail.getText());
        String password = getValue(binding.inputPassword.getText());
        String confirmPassword = getValue(binding.inputConfirmPassword.getText());

        if (TextUtils.isEmpty(name)) {
            binding.inputLayoutFullName.setError(getString(R.string.error_name));
            return;
        }
        if (!isValidEmail(email)) {
            binding.inputLayoutEmail.setError(getString(R.string.error_email));
            return;
        }
        if (TextUtils.isEmpty(password) || password.length() < 6) {
            binding.inputLayoutPassword.setError(getString(R.string.error_password_length));
            return;
        }
        if (!password.equals(confirmPassword)) {
            binding.inputLayoutConfirmPassword.setError(getString(R.string.error_password_mismatch));
            return;
        }

        setLoading(true);
        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && firebaseAuth.getCurrentUser() != null) {
                        Map<String, Object> profile = new HashMap<>();
                        profile.put("displayName", name);
                        profile.put("email", email);
                        usersRef.child(firebaseAuth.getCurrentUser().getUid())
                                .child("profile")
                                .setValue(profile);

                        Toast.makeText(this, R.string.message_account_created, Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(this, MainActivity.class));
                        finishAffinity();
                    } else {
                        setLoading(false);
                        Toast.makeText(this,
                                task.getException() != null
                                        ? task.getException().getMessage()
                                        : getString(R.string.error_auth_generic),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void setLoading(boolean loading) {
        binding.buttonRegister.setEnabled(!loading);
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void clearErrors() {
        binding.inputLayoutFullName.setError(null);
        binding.inputLayoutEmail.setError(null);
        binding.inputLayoutPassword.setError(null);
        binding.inputLayoutConfirmPassword.setError(null);
    }

    private boolean isValidEmail(@Nullable String email) {
        return !TextUtils.isEmpty(email) && Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    private String getValue(@Nullable CharSequence text) {
        return text == null ? "" : text.toString().trim();
    }
}