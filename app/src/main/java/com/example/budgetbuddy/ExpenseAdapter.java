package com.example.budgetbuddy;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ViewHolder> {
    private final Context context;
    private final List<Expense> expenses;

    public ExpenseAdapter(Context context, List<Expense> expenses) {
        this.context = context;
        this.expenses = expenses;
    }

    @NonNull
    @Override
    public ExpenseAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_expense, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ExpenseAdapter.ViewHolder holder, int position) {
        Expense e = expenses.get(position);
        holder.title.setText(e.getTitle());
        holder.category.setText(e.getCategory());
        holder.date.setText(e.getDate());

        NumberFormat pesoFormat = NumberFormat.getCurrencyInstance(new Locale("en", "PH"));
        holder.amount.setText(pesoFormat.format(e.getAmount()));

        holder.editBtn.setOnClickListener(v -> {
            Intent intent = new Intent(context, ExpenseFormActivity.class);
            intent.putExtra("mode", "edit");
            intent.putExtra("expenseId", e.getId());
            intent.putExtra("title", e.getTitle());
            intent.putExtra("amount", e.getAmount());
            intent.putExtra("category", e.getCategory());
            intent.putExtra("date", e.getDate());
            intent.putExtra("notes", e.getNotes());
            context.startActivity(intent);
        });

        holder.deleteBtn.setOnClickListener(v -> {
            new AlertDialog.Builder(context)
                    .setTitle("Delete expense")
                    .setMessage("Are you sure you want to delete this expense?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
                        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
                        FirebaseDatabase.getInstance().getReference("users")
                                .child(uid).child("expenses").child(e.getId())
                                .removeValue();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    @Override
    public int getItemCount() {
        return expenses == null ? 0 : expenses.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView title, amount, category, date;
        ImageButton editBtn, deleteBtn;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.expTitle);
            amount = itemView.findViewById(R.id.expAmount);
            category = itemView.findViewById(R.id.expCategory);
            date = itemView.findViewById(R.id.expDate);
            editBtn = itemView.findViewById(R.id.btnEdit);
            deleteBtn = itemView.findViewById(R.id.btnDelete);
        }
    }
}
