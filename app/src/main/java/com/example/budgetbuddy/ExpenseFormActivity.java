package com.example.budgetbuddy;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.budgetbuddy.databinding.ActivityExpenseFormBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class ExpenseFormActivity extends AppCompatActivity {
    private ActivityExpenseFormBinding binding;
    private DatabaseReference expensesRef;
    private String expenseId;
    private boolean isEdit = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityExpenseFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Setup Toolbar with Back Button
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle("Add Transaction");
        }

        // Check if user is authenticated
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            finish();
            return;
        }

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        expensesRef = FirebaseDatabase.getInstance().getReference("users").child(uid).child("expenses");

        // Set default type to Expense
        binding.radioExpense.setChecked(true);

        // Setup Category Dropdown
        setupCategoryDropdown();

        // Setup Account Dropdown
        setupAccountDropdown();

        // Set today's date as default
        Calendar cal = Calendar.getInstance();
        SimpleDateFormat dateFormat = new SimpleDateFormat("MM/dd/yyyy", Locale.getDefault());
        binding.formDate.setText(dateFormat.format(cal.getTime()));

        // Date picker
        binding.formDate.setOnClickListener(v -> showDatePicker());

        // Listen to type changes to update category list
        binding.radioGroupType.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.radioIncome) {
                setupIncomeCategoryDropdown();
            } else {
                setupCategoryDropdown();
            }
        });

        // Check if edit mode
        String mode = getIntent().getStringExtra("mode");
        if ("edit".equals(mode)) {
            isEdit = true;
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Edit Transaction");
            }
            loadExpenseData();
        }

        binding.btnSaveExpense.setOnClickListener(v -> saveExpense());
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        // Handle back button click
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onBackPressed() {
        // You can add a confirmation dialog here if needed
        super.onBackPressed();
        finish();
    }

    private void setupCategoryDropdown() {
        String[] categories = getResources().getStringArray(R.array.expense_categories);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                categories
        );
        binding.formCategory.setAdapter(adapter);

        // Make it show dropdown on click
        binding.formCategory.setOnClickListener(v -> binding.formCategory.showDropDown());

        // Show dropdown when focused
        binding.formCategory.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                binding.formCategory.showDropDown();
            }
        });
    }

    private void setupIncomeCategoryDropdown() {
        String[] incomeCategories = getResources().getStringArray(R.array.income_categories);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                incomeCategories
        );
        binding.formCategory.setAdapter(adapter);
        binding.formCategory.setText("", false); // Clear previous selection

        // Make it show dropdown on click
        binding.formCategory.setOnClickListener(v -> binding.formCategory.showDropDown());

        // Show dropdown when focused
        binding.formCategory.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                binding.formCategory.showDropDown();
            }
        });
    }

    private void setupAccountDropdown() {
        String[] accounts = getResources().getStringArray(R.array.accounts);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                accounts
        );
        binding.formAccount.setAdapter(adapter);
        binding.formAccount.setText("Cash", false); // Set default

        // Make it show dropdown on click
        binding.formAccount.setOnClickListener(v -> binding.formAccount.showDropDown());

        // Show dropdown when focused
        binding.formAccount.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                binding.formAccount.showDropDown();
            }
        });
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();

        // Parse current date if exists
        String currentDate = binding.formDate.getText() != null ? binding.formDate.getText().toString() : "";
        if (!currentDate.isEmpty()) {
            try {
                SimpleDateFormat dateFormat = new SimpleDateFormat("MM/dd/yyyy", Locale.getDefault());
                calendar.setTime(dateFormat.parse(currentDate));
            } catch (Exception e) {
                // Use current date if parsing fails
            }
        }

        new DatePickerDialog(
                this,
                (view, year, month, day) -> {
                    binding.formDate.setText((month + 1) + "/" + day + "/" + year);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private void loadExpenseData() {
        expenseId = getIntent().getStringExtra("expenseId");
        String title = getIntent().getStringExtra("title");
        double amount = getIntent().getDoubleExtra("amount", 0.0);
        String category = getIntent().getStringExtra("category");
        String date = getIntent().getStringExtra("date");
        String notes = getIntent().getStringExtra("notes");
        String type = getIntent().getStringExtra("type");
        String account = getIntent().getStringExtra("account");

        binding.formTitle.setText(title);
        binding.formAmount.setText(String.valueOf(amount));
        binding.formCategory.setText(category, false);
        binding.formDate.setText(date);
        binding.formNotes.setText(notes != null ? notes : "");
        binding.formAccount.setText(account != null ? account : "Cash", false);

        if (Expense.TYPE_INCOME.equals(type)) {
            binding.radioIncome.setChecked(true);
            setupIncomeCategoryDropdown();
            binding.formCategory.setText(category, false);
        } else {
            binding.radioExpense.setChecked(true);
            setupCategoryDropdown();
            binding.formCategory.setText(category, false);
        }
    }

    private void saveExpense() {
        String title = binding.formTitle.getText() != null ? binding.formTitle.getText().toString().trim() : "";
        String amountStr = binding.formAmount.getText() != null ? binding.formAmount.getText().toString().trim() : "";
        String category = binding.formCategory.getText() != null ? binding.formCategory.getText().toString().trim() : "";
        String date = binding.formDate.getText() != null ? binding.formDate.getText().toString().trim() : "";
        String notes = binding.formNotes.getText() != null ? binding.formNotes.getText().toString().trim() : "";
        String account = binding.formAccount.getText() != null ? binding.formAccount.getText().toString().trim() : "Cash";
        String type = binding.radioIncome.isChecked() ? Expense.TYPE_INCOME : Expense.TYPE_EXPENSE;

        // Validation
        if (TextUtils.isEmpty(title)) {
            binding.formTitle.setError("Title is required");
            binding.formTitle.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(amountStr)) {
            binding.formAmount.setError("Amount is required");
            binding.formAmount.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(category)) {
            binding.formCategory.setError("Category is required");
            binding.formCategory.requestFocus();
            Toast.makeText(this, "Please select a category", Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(date)) {
            Toast.makeText(this, "Please select a date", Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(account)) {
            binding.formAccount.setError("Account is required");
            binding.formAccount.requestFocus();
            Toast.makeText(this, "Please select an account", Toast.LENGTH_SHORT).show();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
            if (amount <= 0) {
                binding.formAmount.setError("Amount must be greater than 0");
                binding.formAmount.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            binding.formAmount.setError("Invalid amount");
            binding.formAmount.requestFocus();
            return;
        }

        // Disable button to prevent double submission
        binding.btnSaveExpense.setEnabled(false);

        // Save to Firebase
        if (isEdit && expenseId != null) {
            // Update existing expense
            Expense expense = new Expense(expenseId, title, category, amount, date, notes, type, account);
            expensesRef.child(expenseId).setValue(expense)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Transaction updated!", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        binding.btnSaveExpense.setEnabled(true);
                        Toast.makeText(this, "Failed to update: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        } else {
            // Create new expense
            String id = expensesRef.push().getKey();
            if (id == null) {
                binding.btnSaveExpense.setEnabled(true);
                Toast.makeText(this, "Failed to create transaction", Toast.LENGTH_SHORT).show();
                return;
            }

            Expense expense = new Expense(id, title, category, amount, date, notes, type, account);
            expensesRef.child(id).setValue(expense)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Transaction added!", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        binding.btnSaveExpense.setEnabled(true);
                        Toast.makeText(this, "Failed to add: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        }
    }
}