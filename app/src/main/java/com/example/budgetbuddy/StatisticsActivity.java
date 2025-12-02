package com.example.budgetbuddy;

import android.graphics.Color;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.budgetbuddy.databinding.ActivityStatisticsBinding;
import com.example.budgetbuddy.Expense;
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

public class StatisticsActivity extends AppCompatActivity {

    private ActivityStatisticsBinding binding;
    private DatabaseReference expensesRef;
    private final List<Expense> allExpenses = new ArrayList<>();
    private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "PH"));
    private String selectedPeriod = "This Month";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStatisticsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Statistics");
        }

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            finish();
            return;
        }

        expensesRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(currentUser.getUid())
                .child("expenses");

        setupPeriodSelector();
        loadExpenses();
    }

    private void setupPeriodSelector() {
        String[] periods = {"This Week", "This Month", "Last Month", "This Year", "All Time"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, periods);
        binding.spinnerPeriod.setAdapter(adapter);
        binding.spinnerPeriod.setText("This Month", false);

        binding.spinnerPeriod.setOnItemClickListener((parent, view, position, id) -> {
            selectedPeriod = periods[position];
            calculateStatistics();
        });
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void loadExpenses() {
        binding.progressBar.setVisibility(View.VISIBLE);
        expensesRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allExpenses.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    Expense expense = child.getValue(Expense.class);
                    if (expense != null) {
                        expense.setId(child.getKey());
                        if (expense.getType() == null) expense.setType(Expense.TYPE_EXPENSE);
                        if (expense.getAccount() == null) expense.setAccount("Cash");
                        allExpenses.add(expense);
                    }
                }
                calculateStatistics();
                binding.progressBar.setVisibility(View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(StatisticsActivity.this, error.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void calculateStatistics() {
        List<Expense> filteredExpenses = filterByPeriod(allExpenses, selectedPeriod);

        double totalIncome = 0;
        double totalExpense = 0;
        Map<String, Double> categoryExpenses = new HashMap<>();
        Map<String, Double> categoryIncome = new HashMap<>();
        Map<String, Integer> categoryCount = new HashMap<>();

        String mostExpensiveCategory = "";
        double maxCategoryAmount = 0;
        int totalTransactions = filteredExpenses.size();

        for (Expense expense : filteredExpenses) {
            double amount = expense.getAmount();
            String category = expense.getCategory();

            if (Expense.TYPE_INCOME.equals(expense.getType())) {
                totalIncome += amount;
                categoryIncome.put(category, categoryIncome.getOrDefault(category, 0.0) + amount);
            } else {
                totalExpense += amount;
                double categoryTotal = categoryExpenses.getOrDefault(category, 0.0) + amount;
                categoryExpenses.put(category, categoryTotal);

                if (categoryTotal > maxCategoryAmount) {
                    maxCategoryAmount = categoryTotal;
                    mostExpensiveCategory = category;
                }
            }

            categoryCount.put(category, categoryCount.getOrDefault(category, 0) + 1);
        }

        double balance = totalIncome - totalExpense;
        double savingsRate = totalIncome > 0 ? (balance / totalIncome) * 100 : 0;

        // Update UI with Peso format
        binding.textTotalIncome.setText(currencyFormat.format(totalIncome));
        binding.textTotalExpense.setText(currencyFormat.format(totalExpense));
        binding.textBalance.setText(currencyFormat.format(balance));
        binding.textSavingsRate.setText(String.format(Locale.getDefault(), "%.1f%%", savingsRate));
        binding.textTotalTransactions.setText(String.valueOf(totalTransactions));

        if (!mostExpensiveCategory.isEmpty()) {
            binding.textTopCategory.setText(mostExpensiveCategory);
            binding.textTopCategoryAmount.setText(currencyFormat.format(maxCategoryAmount));
        } else {
            binding.textTopCategory.setText("N/A");
            binding.textTopCategoryAmount.setText(currencyFormat.format(0));
        }

        // Average per transaction
        double avgExpense = totalTransactions > 0 ? totalExpense / totalTransactions : 0;
        binding.textAvgTransaction.setText(currencyFormat.format(avgExpense));

        // Display category breakdown
        displayCategoryBreakdown(categoryExpenses, totalExpense);
    }

    private void displayCategoryBreakdown(Map<String, Double> categoryExpenses, double totalExpense) {
        binding.layoutCategoryBreakdown.removeAllViews();

        if (categoryExpenses.isEmpty()) {
            android.widget.TextView emptyView = new android.widget.TextView(this);
            emptyView.setText("No expense data available");
            emptyView.setGravity(android.view.Gravity.CENTER);
            emptyView.setPadding(16, 16, 16, 16);
            binding.layoutCategoryBreakdown.addView(emptyView);
            return;
        }

        List<Map.Entry<String, Double>> sortedCategories = new ArrayList<>(categoryExpenses.entrySet());
        sortedCategories.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        for (Map.Entry<String, Double> entry : sortedCategories) {
            View categoryView = getLayoutInflater().inflate(R.layout.item_category_stat, binding.layoutCategoryBreakdown, false);

            android.widget.TextView categoryName = categoryView.findViewById(R.id.textCategoryName);
            android.widget.TextView categoryAmount = categoryView.findViewById(R.id.textCategoryAmount);
            android.widget.TextView categoryPercentage = categoryView.findViewById(R.id.textCategoryPercentage);
            android.widget.ProgressBar progressBar = categoryView.findViewById(R.id.progressCategory);

            String category = entry.getKey();
            double amount = entry.getValue();
            double percentage = totalExpense > 0 ? (amount / totalExpense) * 100 : 0;

            categoryName.setText(category);
            categoryAmount.setText(currencyFormat.format(amount));
            categoryPercentage.setText(String.format(Locale.getDefault(), "%.1f%%", percentage));
            progressBar.setProgress((int) percentage);

            binding.layoutCategoryBreakdown.addView(categoryView);
        }
    }

    private List<Expense> filterByPeriod(List<Expense> expenses, String period) {
        List<Expense> filtered = new ArrayList<>();
        Calendar now = Calendar.getInstance();
        SimpleDateFormat dateFormat = new SimpleDateFormat("MM/dd/yyyy", Locale.getDefault());

        for (Expense expense : expenses) {
            try {
                Date expenseDate = dateFormat.parse(expense.getDate());
                if (expenseDate == null) continue;

                Calendar expenseCal = Calendar.getInstance();
                expenseCal.setTime(expenseDate);

                boolean include = false;

                switch (period) {
                    case "This Week":
                        int currentWeek = now.get(Calendar.WEEK_OF_YEAR);
                        int expenseWeek = expenseCal.get(Calendar.WEEK_OF_YEAR);
                        int currentYear = now.get(Calendar.YEAR);
                        int expenseYear = expenseCal.get(Calendar.YEAR);
                        include = (currentWeek == expenseWeek && currentYear == expenseYear);
                        break;

                    case "This Month":
                        include = (now.get(Calendar.MONTH) == expenseCal.get(Calendar.MONTH) &&
                                now.get(Calendar.YEAR) == expenseCal.get(Calendar.YEAR));
                        break;

                    case "Last Month":
                        Calendar lastMonth = Calendar.getInstance();
                        lastMonth.add(Calendar.MONTH, -1);
                        include = (lastMonth.get(Calendar.MONTH) == expenseCal.get(Calendar.MONTH) &&
                                lastMonth.get(Calendar.YEAR) == expenseCal.get(Calendar.YEAR));
                        break;

                    case "This Year":
                        include = (now.get(Calendar.YEAR) == expenseCal.get(Calendar.YEAR));
                        break;

                    case "All Time":
                        include = true;
                        break;
                }

                if (include) {
                    filtered.add(expense);
                }
            } catch (ParseException e) {
                e.printStackTrace();
            }
        }

        return filtered;
    }
}