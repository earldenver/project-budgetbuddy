package com.example.budgetbuddy;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private DatabaseReference expensesRef;
    private List<Expense> expenseList;
    private ExpenseAdapter adapter;
    private TextView tvBalance;
    private TextView tvEmptyState;
    private ValueEventListener valueEventListener;
    private Toolbar toolbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        expensesRef = FirebaseDatabase.getInstance().getReference("users").child(uid).child("expenses");

        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        tvBalance = findViewById(R.id.tvBalance);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        RecyclerView recyclerView = findViewById(R.id.recyclerExpenses);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        expenseList = new ArrayList<>();
        adapter = new ExpenseAdapter(this, expenseList);
        recyclerView.setAdapter(adapter);

        ImageButton btnAdd = findViewById(R.id.btnAdd);
        FloatingActionButton fabLogout = findViewById(R.id.fabLogout);

        btnAdd.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, ExpenseFormActivity.class)));

        fabLogout.setOnClickListener(v -> showLogoutDialog());

        loadExpenses();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_budgets) {
            startActivity(new Intent(this, BudgetActivity.class));
            return true;
        } else if (id == R.id.action_statistics) {
            startActivity(new Intent(this, StatisticsActivity.class));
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
                    startActivity(new Intent(MainActivity.this, LoginActivity.class));
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void loadExpenses() {
        if (valueEventListener != null) {
            expensesRef.removeEventListener(valueEventListener);
        }

        valueEventListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                expenseList.clear();
                double totalIncome = 0.0;
                double totalExpense = 0.0;

                for (DataSnapshot child : snapshot.getChildren()) {
                    Expense e = child.getValue(Expense.class);
                    if (e != null) {
                        e.setId(child.getKey());
                        if (e.getType() == null) {
                            e.setType(Expense.TYPE_EXPENSE);
                        }
                        if (e.getAccount() == null) {
                            e.setAccount("Cash");
                        }
                        expenseList.add(e);

                        if (Expense.TYPE_INCOME.equals(e.getType())) {
                            totalIncome += e.getAmount();
                        } else {
                            totalExpense += e.getAmount();
                        }
                    }
                }

                adapter.notifyDataSetChanged();

                double balance = totalIncome - totalExpense;
                NumberFormat peso = NumberFormat.getCurrencyInstance(new Locale("en", "PH"));
                tvBalance.setText(peso.format(balance));

                if (expenseList.isEmpty()) {
                    tvEmptyState.setVisibility(View.VISIBLE);
                } else {
                    tvEmptyState.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(MainActivity.this, "Failed to load: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        };

        expensesRef.addValueEventListener(valueEventListener);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (valueEventListener != null && expensesRef != null) {
            expensesRef.removeEventListener(valueEventListener);
        }
    }
}