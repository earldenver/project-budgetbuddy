package com.example.budgetbuddy;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;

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
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseAuth = FirebaseAuth.getInstance();
        usersRef = FirebaseDatabase.getInstance().getReference("users");

        // Setup toolbar
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Create Account");
        }

        binding.buttonRegister.setOnClickListener(v -> attemptRegister());
    }

    private void attemptRegister() {
        String name = binding.inputFullName.getText() != null ? binding.inputFullName.getText().toString().trim() : "";
        String email = binding.inputEmail.getText() != null ? binding.inputEmail.getText().toString().trim() : "";
        String password = binding.inputPassword.getText() != null ? binding.inputPassword.getText().toString().trim() : "";
        String confirmPassword = binding.inputConfirmPassword.getText() != null ? binding.inputConfirmPassword.getText().toString().trim() : "";

        // Reset errors
        binding.inputFullName.setError(null);
        binding.inputEmail.setError(null);
        binding.inputPassword.setError(null);
        binding.inputConfirmPassword.setError(null);

        // Validation
        boolean hasError = false;

        if (TextUtils.isEmpty(name)) {
            binding.inputFullName.setError("Name is required");
            binding.inputFullName.requestFocus();
            hasError = true;
        }

        if (TextUtils.isEmpty(email)) {
            binding.inputEmail.setError("Email is required");
            if (!hasError) binding.inputEmail.requestFocus();
            hasError = true;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.inputEmail.setError("Enter a valid email");
            if (!hasError) binding.inputEmail.requestFocus();
            hasError = true;
        }

        if (TextUtils.isEmpty(password)) {
            binding.inputPassword.setError("Password is required");
            if (!hasError) binding.inputPassword.requestFocus();
            hasError = true;
        } else if (password.length() < 6) {
            binding.inputPassword.setError("Password must be at least 6 characters");
            if (!hasError) binding.inputPassword.requestFocus();
            hasError = true;
        }

        if (TextUtils.isEmpty(confirmPassword)) {
            binding.inputConfirmPassword.setError("Confirm your password");
            if (!hasError) binding.inputConfirmPassword.requestFocus();
            hasError = true;
        } else if (!password.equals(confirmPassword)) {
            binding.inputConfirmPassword.setError("Passwords do not match");
            if (!hasError) binding.inputConfirmPassword.requestFocus();
            hasError = true;
        }

        if (hasError) {
            return;
        }

        // Show progress
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.buttonRegister.setEnabled(false);

        // Create user account
        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    binding.progressBar.setVisibility(View.GONE);
                    binding.buttonRegister.setEnabled(true);

                    if (task.isSuccessful()) {
                        // Save user profile to database
                        String uid = firebaseAuth.getCurrentUser().getUid();
                        Map<String, Object> profile = new HashMap<>();
                        profile.put("name", name);
                        profile.put("email", email);

                        usersRef.child(uid).child("profile").setValue(profile)
                                .addOnSuccessListener(aVoid -> {
                                    Toast.makeText(this, "Account created! Please login.", Toast.LENGTH_SHORT).show();
                                    // Sign out and redirect to login
                                    firebaseAuth.signOut();
                                    startActivity(new Intent(this, LoginActivity.class));
                                    finish();
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(this, "Failed to save profile: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                });
                    } else {
                        String errorMessage = "Registration failed";
                        if (task.getException() != null) {
                            errorMessage = task.getException().getMessage();
                        }
                        Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show();
                    }
                });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}