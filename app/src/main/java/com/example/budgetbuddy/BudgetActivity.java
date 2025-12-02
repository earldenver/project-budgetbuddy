package com.example.budgetbuddy;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.budgetbuddy.databinding.ActivityBudgetBinding;
import com.example.budgetbuddy.databinding.DialogAddBudgetBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.NumberFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class BudgetActivity extends AppCompatActivity {

    private ActivityBudgetBinding binding;
    private DatabaseReference budgetRef;
    private DatabaseReference expensesRef;
    private BudgetAdapter adapter;
    private final List<Budget> budgets = new ArrayList<>();
    private final Map<String, Double> categorySpending = new HashMap<>();
    private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "PH"));
    private ValueEventListener budgetListener;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityBudgetBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle("Budget Management");
        }

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            finish();
            return;
        }

        String uid = currentUser.getUid();
        budgetRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(uid)
                .child("budgets");

        expensesRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(uid)
                .child("expenses");

        adapter = new BudgetAdapter();
        binding.recyclerBudgets.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerBudgets.setAdapter(adapter);

        binding.fabAddBudget.setOnClickListener(v -> showAddBudgetDialog(null));

        adapter.setDeleteListener(this::deleteBudget);
        adapter.setEditListener(this::showAddBudgetDialog);

        loadData();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (budgetListener != null && budgetRef != null) {
            budgetRef.removeEventListener(budgetListener);
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        finish();
    }

    private void loadData() {
        binding.progressBar.setVisibility(View.VISIBLE);

        budgetListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                budgets.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    Budget budget = child.getValue(Budget.class);
                    if (budget != null) {
                        budget.setId(child.getKey());
                        budgets.add(budget);
                    }
                }
                loadExpenses();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(BudgetActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_LONG).show();
            }
        };
        budgetRef.addValueEventListener(budgetListener);
    }

    private void loadExpenses() {
        expensesRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                categorySpending.clear();
                SimpleDateFormat dateFormat = new SimpleDateFormat("MM/dd/yyyy", Locale.getDefault());
                Calendar now = Calendar.getInstance();

                for (DataSnapshot child : snapshot.getChildren()) {
                    Expense expense = child.getValue(Expense.class);
                    if (expense != null) {
                        String type = expense.getType();
                        if (type == null || Expense.TYPE_EXPENSE.equals(type)) {
                            try {
                                String dateStr = expense.getDate();
                                if (dateStr != null && !dateStr.isEmpty()) {
                                    Date expenseDate = dateFormat.parse(dateStr);
                                    if (expenseDate != null) {
                                        Calendar expenseCal = Calendar.getInstance();
                                        expenseCal.setTime(expenseDate);

                                        if (now.get(Calendar.MONTH) == expenseCal.get(Calendar.MONTH) &&
                                                now.get(Calendar.YEAR) == expenseCal.get(Calendar.YEAR)) {
                                            String category = expense.getCategory();
                                            if (category != null) {
                                                Double currentSpending = categorySpending.get(category);
                                                double newSpending = (currentSpending != null ? currentSpending : 0.0) + expense.getAmount();
                                                categorySpending.put(category, newSpending);
                                            }
                                        }
                                    }
                                }
                            } catch (ParseException e) {
                                // Skip invalid dates
                            }
                        }
                    }
                }

                updateBudgetProgress();
                binding.progressBar.setVisibility(View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(BudgetActivity.this, "Error loading expenses", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateBudgetProgress() {
        double totalBudget = 0;
        double totalSpent = 0;

        for (Budget budget : budgets) {
            double spent = categorySpending.getOrDefault(budget.getCategory(), 0.0);
            budget.setSpent(spent);
            totalBudget += budget.getAmount();
            totalSpent += spent;
        }

        adapter.submitList(new ArrayList<>(budgets));

        binding.textTotalBudget.setText(currencyFormat.format(totalBudget));
        binding.textTotalSpent.setText(currencyFormat.format(totalSpent));
        binding.textRemaining.setText(currencyFormat.format(totalBudget - totalSpent));

        if (totalBudget > 0) {
            int percentage = (int) ((totalSpent / totalBudget) * 100);
            binding.progressOverall.setProgress(Math.min(percentage, 100));
            binding.textOverallPercentage.setText(percentage + "%");
        } else {
            binding.progressOverall.setProgress(0);
            binding.textOverallPercentage.setText("0%");
        }

        binding.textEmptyState.setVisibility(budgets.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showAddBudgetDialog(Budget existingBudget) {
        DialogAddBudgetBinding dialogBinding = DialogAddBudgetBinding.inflate(getLayoutInflater());

        // Setup Category Dropdown
        String[] categories = getResources().getStringArray(R.array.expense_categories);
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                categories
        );
        dialogBinding.inputCategory.setAdapter(categoryAdapter);

        // Make dropdown show on click
        dialogBinding.inputCategory.setOnClickListener(v -> dialogBinding.inputCategory.showDropDown());

        // Show dropdown when focused
        dialogBinding.inputCategory.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                dialogBinding.inputCategory.showDropDown();
            }
        });

        boolean isEdit = existingBudget != null;
        if (isEdit) {
            dialogBinding.inputCategory.setText(existingBudget.getCategory(), false);
            dialogBinding.inputAmount.setText(String.valueOf(existingBudget.getAmount()));
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(isEdit ? "Edit Budget" : "Add Budget")
                .setView(dialogBinding.getRoot())
                .setPositiveButton("Save", null) // Set to null first
                .setNegativeButton("Cancel", null)
                .create();

        dialog.show();

        // Override positive button to prevent auto-dismiss
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String category = dialogBinding.inputCategory.getText() != null
                    ? dialogBinding.inputCategory.getText().toString().trim()
                    : "";
            String amountStr = dialogBinding.inputAmount.getText() != null
                    ? dialogBinding.inputAmount.getText().toString().trim()
                    : "";

            if (TextUtils.isEmpty(category)) {
                dialogBinding.inputCategory.setError("Please select a category");
                dialogBinding.inputCategory.requestFocus();
                Toast.makeText(this, "Please select a category", Toast.LENGTH_SHORT).show();
                return;
            }

            if (TextUtils.isEmpty(amountStr)) {
                dialogBinding.inputAmount.setError("Please enter an amount");
                dialogBinding.inputAmount.requestFocus();
                Toast.makeText(this, "Please enter an amount", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                double amount = Double.parseDouble(amountStr);
                if (amount <= 0) {
                    dialogBinding.inputAmount.setError("Amount must be greater than 0");
                    dialogBinding.inputAmount.requestFocus();
                    Toast.makeText(this, "Amount must be greater than 0", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (isEdit) {
                    updateBudget(existingBudget.getId(), category, amount);
                } else {
                    saveBudget(category, amount);
                }

                dialog.dismiss(); // Dismiss only if validation passes
            } catch (NumberFormatException e) {
                dialogBinding.inputAmount.setError("Invalid amount");
                dialogBinding.inputAmount.requestFocus();
                Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveBudget(String category, double amount) {
        String budgetId = budgetRef.push().getKey();
        if (budgetId == null) {
            Toast.makeText(this, "Failed to create budget", Toast.LENGTH_SHORT).show();
            return;
        }

        Budget budget = new Budget(budgetId, category, amount, 0);
        budgetRef.child(budgetId).setValue(budget)
                .addOnSuccessListener(aVoid ->
                        Toast.makeText(this, "Budget added successfully!", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to add budget: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void updateBudget(String budgetId, String category, double amount) {
        if (budgetId == null) {
            Toast.makeText(this, "Invalid budget ID", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("category", category);
        updates.put("amount", amount);

        budgetRef.child(budgetId).updateChildren(updates)
                .addOnSuccessListener(aVoid ->
                        Toast.makeText(this, "Budget updated successfully!", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to update budget: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void deleteBudget(Budget budget) {
        if (budget == null || budget.getId() == null) {
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Delete Budget")
                .setMessage("Are you sure you want to delete this budget for " + budget.getCategory() + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    budgetRef.child(budget.getId()).removeValue()
                            .addOnSuccessListener(aVoid ->
                                    Toast.makeText(this, "Budget deleted successfully!", Toast.LENGTH_SHORT).show())
                            .addOnFailureListener(e ->
                                    Toast.makeText(this, "Failed to delete: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}