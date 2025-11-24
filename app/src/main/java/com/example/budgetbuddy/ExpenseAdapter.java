package com.example.budgetbuddy;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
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

        NumberFormat pesoFormat = NumberFormat.getCurrencyInstance(new Locale("en", "PH"));
        String amountText = pesoFormat.format(e.getAmount());

        if (Expense.TYPE_INCOME.equals(e.getType())) {
            holder.amount.setText("+" + amountText);
            holder.amount.setTextColor(Color.parseColor("#4CAF50"));
        } else {
            holder.amount.setText("-" + amountText);
            holder.amount.setTextColor(Color.parseColor("#F44336"));
        }

        setCategoryIcon(holder, e.getCategory());

        holder.editBtn.setOnClickListener(v -> {
            Intent intent = new Intent(context, ExpenseFormActivity.class);
            intent.putExtra("mode", "edit");
            intent.putExtra("expenseId", e.getId());
            intent.putExtra("title", e.getTitle());
            intent.putExtra("amount", e.getAmount());
            intent.putExtra("category", e.getCategory());
            intent.putExtra("date", e.getDate());
            intent.putExtra("notes", e.getNotes() != null ? e.getNotes() : "");
            intent.putExtra("type", e.getType() != null ? e.getType() : Expense.TYPE_EXPENSE);
            intent.putExtra("account", e.getAccount() != null ? e.getAccount() : "Cash");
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

    private void setCategoryIcon(ViewHolder holder, String category) {
        int iconRes = android.R.drawable.ic_menu_compass;
        int colorRes = Color.parseColor("#FF9800");

        if (category != null) {
            String cat = category.toLowerCase();
            if (cat.contains("food") || cat.contains("dining") || cat.contains("groceries") || cat.contains("dinner")) {
                iconRes = android.R.drawable.ic_menu_myplaces;
                colorRes = Color.parseColor("#FF5722");
            } else if (cat.contains("transport") || cat.contains("bus") || cat.contains("taxi")) {
                iconRes = android.R.drawable.ic_menu_directions;
                colorRes = Color.parseColor("#2196F3");
            } else if (cat.contains("bills") || cat.contains("utilities") || cat.contains("credit")) {
                iconRes = android.R.drawable.ic_menu_agenda;
                colorRes = Color.parseColor("#9C27B0");
            } else if (cat.contains("entertainment") || cat.contains("movie") || cat.contains("fun")) {
                iconRes = android.R.drawable.ic_menu_camera;
                colorRes = Color.parseColor("#4CAF50");
            } else if (cat.contains("shopping")) {
                iconRes = android.R.drawable.ic_menu_view;
                colorRes = Color.parseColor("#FF9800");
            }
        }

        holder.iconView.setBackgroundColor(colorRes);
        holder.iconImage.setImageResource(iconRes);
        holder.iconImage.setColorFilter(Color.WHITE);
    }

    @Override
    public int getItemCount() {
        return expenses == null ? 0 : expenses.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView title, amount, category;
        ImageButton editBtn, deleteBtn;
        View iconView;
        ImageView iconImage;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.expTitle);
            amount = itemView.findViewById(R.id.expAmount);
            category = itemView.findViewById(R.id.expCategory);
            editBtn = itemView.findViewById(R.id.btnEdit);
            deleteBtn = itemView.findViewById(R.id.btnDelete);
            iconView = itemView.findViewById(R.id.iconCategory);
            iconImage = itemView.findViewById(R.id.imgCategoryIcon);
        }
    }
}