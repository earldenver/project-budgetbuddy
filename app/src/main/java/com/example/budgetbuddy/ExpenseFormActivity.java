package com.example.budgetbuddy;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.Calendar;
import java.util.Locale;

public class ExpenseFormActivity extends AppCompatActivity {
    private EditText etTitle, etAmount, etCategory, etNotes, etDate;
    private Button btnSave;
    private DatabaseReference expensesRef;
    private String mode = "create";
    private String expenseId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_form); // matches your layout file name

        etTitle = findViewById(R.id.formTitle);
        etAmount = findViewById(R.id.formAmount);
        etCategory = findViewById(R.id.formCategory);
        etNotes = findViewById(R.id.formNotes);
        etDate = findViewById(R.id.formDate);
        btnSave = findViewById(R.id.btnSaveExpense);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            finish(); // guard
            return;
        }
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        expensesRef = FirebaseDatabase.getInstance().getReference("users").child(uid).child("expenses");

        etDate.setOnClickListener(v -> {
            final Calendar c = Calendar.getInstance();
            int year = c.get(Calendar.YEAR);
            int month = c.get(Calendar.MONTH);
            int day = c.get(Calendar.DAY_OF_MONTH);
            DatePickerDialog dpd = new DatePickerDialog(ExpenseFormActivity.this,
                    (view, y, m, d) -> etDate.setText(String.format(Locale.getDefault(), "%04d-%02d-%02d", y, m+1, d)),
                    year, month, day);
            dpd.show();
        });

        if ("edit".equals(getIntent().getStringExtra("mode"))) {
            mode = "edit";
            expenseId = getIntent().getStringExtra("expenseId");
            etTitle.setText(getIntent().getStringExtra("title"));
            double amount = getIntent().getDoubleExtra("amount", 0.0);
            etAmount.setText(String.valueOf(amount));
            etCategory.setText(getIntent().getStringExtra("category"));
            etDate.setText(getIntent().getStringExtra("date"));
            etNotes.setText(getIntent().getStringExtra("notes"));
            btnSave.setText("Update");
        }

        btnSave.setOnClickListener(v -> saveExpense());
    }

    private void saveExpense() {
        String title = etTitle.getText().toString().trim();
        String amountStr = etAmount.getText().toString().trim();
        String category = etCategory.getText().toString().trim();
        String date = etDate.getText().toString().trim();
        String notes = etNotes.getText().toString().trim();

        if (TextUtils.isEmpty(title)) { etTitle.setError("Title required"); return; }
        if (TextUtils.isEmpty(amountStr)) { etAmount.setError("Amount required"); return; }
        double amount;
        try { amount = Double.parseDouble(amountStr); } catch (NumberFormatException ex) { etAmount.setError("Invalid amount"); return; }
        if (TextUtils.isEmpty(date)) { etDate.setError("Date required"); return; }

        if ("create".equals(mode)) {
            String id = expensesRef.push().getKey();
            Expense e = new Expense(id, title, amount, category, date, notes);
            expensesRef.child(id).setValue(e).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(ExpenseFormActivity.this, "Expense added", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(ExpenseFormActivity.this, "Failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        } else {
            Expense e = new Expense(expenseId, title, amount, category, date, notes);
            expensesRef.child(expenseId).setValue(e).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(ExpenseFormActivity.this, "Expense updated", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(ExpenseFormActivity.this, "Failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        }
    }
}
