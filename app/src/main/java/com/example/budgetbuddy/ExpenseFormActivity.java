package com.example.budgetbuddy;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.Calendar;
import java.util.Locale;

public class ExpenseFormActivity extends AppCompatActivity {
    private EditText etTitle, etAmount, etNotes, etDate;
    private AutoCompleteTextView etCategory, etAccount;
    private RadioGroup radioGroupType;
    private RadioButton radioIncome, radioExpense;
    private Button btnSave;
    private DatabaseReference expensesRef;
    private String mode = "create";
    private String expenseId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_form);

        etTitle = findViewById(R.id.formTitle);
        etAmount = findViewById(R.id.formAmount);
        etCategory = findViewById(R.id.formCategory);
        etAccount = findViewById(R.id.formAccount);
        etNotes = findViewById(R.id.formNotes);
        etDate = findViewById(R.id.formDate);
        radioGroupType = findViewById(R.id.radioGroupType);
        radioIncome = findViewById(R.id.radioIncome);
        radioExpense = findViewById(R.id.radioExpense);
        btnSave = findViewById(R.id.btnSaveExpense);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            finish();
            return;
        }
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        expensesRef = FirebaseDatabase.getInstance().getReference("users").child(uid).child("expenses");

        // Setup category dropdown
        String[] categories = getResources().getStringArray(R.array.expense_categories);
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, categories);
        etCategory.setAdapter(categoryAdapter);

        // Setup account dropdown
        String[] accounts = getResources().getStringArray(R.array.accounts);
        ArrayAdapter<String> accountAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, accounts);
        etAccount.setAdapter(accountAdapter);

        etDate.setOnClickListener(v -> {
            final Calendar c = Calendar.getInstance();
            int year = c.get(Calendar.YEAR);
            int month = c.get(Calendar.MONTH);
            int day = c.get(Calendar.DAY_OF_MONTH);
            DatePickerDialog dpd = new DatePickerDialog(ExpenseFormActivity.this,
                    (view, y, m, d) -> etDate.setText(String.format(Locale.getDefault(), "%02d/%02d/%04d", m + 1, d, y)),
                    year, month, day);
            dpd.show();
        });

        // Set default date to today
        if (etDate.getText().toString().isEmpty()) {
            Calendar cal = Calendar.getInstance();
            etDate.setText(String.format(Locale.getDefault(), "%02d/%02d/%04d", 
                    cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.YEAR)));
        }

        // Set default account
        if (etAccount.getText().toString().isEmpty()) {
            etAccount.setText("Cash", false);
        }

        // Set default type
        radioExpense.setChecked(true);

        if ("edit".equals(getIntent().getStringExtra("mode"))) {
            mode = "edit";
            expenseId = getIntent().getStringExtra("expenseId");
            etTitle.setText(getIntent().getStringExtra("title"));
            double amount = getIntent().getDoubleExtra("amount", 0.0);
            etAmount.setText(String.valueOf(amount));
            etCategory.setText(getIntent().getStringExtra("category"), false);
            etDate.setText(getIntent().getStringExtra("date"));
            etNotes.setText(getIntent().getStringExtra("notes"));
            
            String type = getIntent().getStringExtra("type");
            if (Expense.TYPE_INCOME.equals(type)) {
                radioIncome.setChecked(true);
            } else {
                radioExpense.setChecked(true);
            }
            
            String account = getIntent().getStringExtra("account");
            if (account != null) {
                etAccount.setText(account, false);
            }
            
            btnSave.setText("Update");
        }

        btnSave.setOnClickListener(v -> saveExpense());
    }

    private void saveExpense() {
        String title = etTitle.getText().toString().trim();
        String amountStr = etAmount.getText().toString().trim();
        String category = etCategory.getText().toString().trim();
        String account = etAccount.getText().toString().trim();
        String date = etDate.getText().toString().trim();
        String notes = etNotes.getText().toString().trim();
        String type = radioIncome.isChecked() ? Expense.TYPE_INCOME : Expense.TYPE_EXPENSE;

        if (TextUtils.isEmpty(title)) { 
            etTitle.setError("Title required"); 
            return; 
        }
        if (TextUtils.isEmpty(amountStr)) { 
            etAmount.setError("Amount required"); 
            return; 
        }
        double amount;
        try { 
            amount = Double.parseDouble(amountStr); 
        } catch (NumberFormatException ex) { 
            etAmount.setError("Invalid amount"); 
            return; 
        }
        if (TextUtils.isEmpty(category)) {
            etCategory.setError("Category required");
            return;
        }
        if (TextUtils.isEmpty(account)) {
            etAccount.setError("Account required");
            return;
        }
        if (TextUtils.isEmpty(date)) { 
            etDate.setError("Date required"); 
            return; 
        }

        if ("create".equals(mode)) {
            String id = expensesRef.push().getKey();
            Expense e = new Expense(id, title, category, amount, date, notes, type, account);
            expensesRef.child(id).setValue(e).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(ExpenseFormActivity.this, "Transaction saved", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(ExpenseFormActivity.this, "Failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        } else {
            Expense e = new Expense(expenseId, title, category, amount, date, notes, type, account);
            expensesRef.child(expenseId).setValue(e).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(ExpenseFormActivity.this, "Transaction updated", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(ExpenseFormActivity.this, "Failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        }
    }
}
