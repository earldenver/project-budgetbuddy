package com.example.budgetbuddy;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.budgetbuddy.databinding.ActivityMainBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private DatabaseReference expensesRef;
    private List<Expense> expenseList = new ArrayList<>();
    private ExpenseAdapter adapter;
    private ValueEventListener listener;
    private NumberFormat currencyFormat;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Check authentication
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        expensesRef = FirebaseDatabase.getInstance().getReference("users").child(uid).child("expenses");
        currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "PH"));

        // Setup toolbar
        setSupportActionBar(binding.toolbar);

        // Setup RecyclerView
        binding.recyclerExpenses.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ExpenseAdapter(this, expenseList);
        binding.recyclerExpenses.setAdapter(adapter);

        // Add button
        binding.btnAdd.setOnClickListener(v -> {
            Intent intent = new Intent(this, ExpenseFormActivity.class);
            startActivity(intent);
        });

        // Setup FAB Logout
        binding.fabLogout.setOnClickListener(v -> showLogoutDialog());

        loadExpenses();
    }

    private void loadExpenses() {
        listener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                expenseList.clear();
                double totalIncome = 0;
                double totalExpense = 0;

                for (DataSnapshot child : snapshot.getChildren()) {
                    Expense e = child.getValue(Expense.class);
                    if (e != null) {
                        e.setId(child.getKey());
                        expenseList.add(e);

                        if (Expense.TYPE_INCOME.equals(e.getType())) {
                            totalIncome += e.getAmount();
                        } else {
                            totalExpense += e.getAmount();
                        }
                    }
                }

                // Sort by date (most recent first)
                Collections.sort(expenseList, (e1, e2) -> e2.getDate().compareTo(e1.getDate()));

                double balance = totalIncome - totalExpense;
                binding.tvBalance.setText(currencyFormat.format(balance));

                adapter.notifyDataSetChanged();

                // Show/hide empty state
                binding.tvEmptyState.setVisibility(
                        expenseList.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE
                );

                // Fun toast for high spending
                if (totalExpense > 10000) {
                    Toast.makeText(MainActivity.this,
                            "Wow! ₱" + String.format("%.2f", totalExpense) + " in expenses! Time to budget? 💰",
                            Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(MainActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        };
        expensesRef.addValueEventListener(listener);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.menu_budget) {
            startActivity(new Intent(this, BudgetActivity.class));
            return true;
        } else if (id == R.id.menu_stats) {
            startActivity(new Intent(this, StatisticsActivity.class));
            return true;
        } else if (id == R.id.menu_logout) {
            showLogoutDialog();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout", (dialog, which) -> {
                    FirebaseAuth.getInstance().signOut();
                    startActivity(new Intent(this, LoginActivity.class));
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listener != null && expensesRef != null) {
            expensesRef.removeEventListener(listener);
        }
    }
}