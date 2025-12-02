package com.example.budgetbuddy;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.budgetbuddy.databinding.ItemBudgetBinding;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BudgetAdapter extends RecyclerView.Adapter<BudgetAdapter.BudgetViewHolder> {

    private final List<Budget> budgets = new ArrayList<>();
    private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "PH"));
    private DeleteListener deleteListener;
    private EditListener editListener;

    public interface DeleteListener {
        void onDelete(Budget budget);
    }

    public interface EditListener {
        void onEdit(Budget budget);
    }

    public void setDeleteListener(DeleteListener listener) {
        this.deleteListener = listener;
    }

    public void setEditListener(EditListener listener) {
        this.editListener = listener;
    }

    public void submitList(List<Budget> data) {
        budgets.clear();
        budgets.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BudgetViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemBudgetBinding binding = ItemBudgetBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new BudgetViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull BudgetViewHolder holder, int position) {
        holder.bind(budgets.get(position));
    }

    @Override
    public int getItemCount() {
        return budgets.size();
    }

    class BudgetViewHolder extends RecyclerView.ViewHolder {
        private final ItemBudgetBinding binding;

        BudgetViewHolder(@NonNull ItemBudgetBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Budget budget) {
            binding.textCategory.setText(budget.getCategory());
            binding.textBudgetAmount.setText(currencyFormat.format(budget.getAmount()));
            binding.textSpent.setText(currencyFormat.format(budget.getSpent()));
            binding.textRemaining.setText(currencyFormat.format(budget.getRemaining()));

            int percentage = budget.getPercentage();
            binding.progressBudget.setProgress(percentage);
            binding.textPercentage.setText(percentage + "%");

            // Color coding
            int color;
            if (budget.isOverBudget()) {
                color = binding.getRoot().getContext().getResources()
                        .getColor(android.R.color.holo_red_dark, null);
            } else if (percentage >= 80) {
                color = binding.getRoot().getContext().getResources()
                        .getColor(android.R.color.holo_orange_dark, null);
            } else {
                color = binding.getRoot().getContext().getResources()
                        .getColor(android.R.color.holo_green_dark, null);
            }

            binding.progressBudget.getProgressDrawable().setColorFilter(
                    color, android.graphics.PorterDuff.Mode.SRC_IN);
            binding.textPercentage.setTextColor(color);

            binding.buttonEdit.setOnClickListener(v -> {
                if (editListener != null) {
                    editListener.onEdit(budget);
                }
            });

            binding.buttonDelete.setOnClickListener(v -> {
                if (deleteListener != null) {
                    deleteListener.onDelete(budget);
                }
            });
        }
    }
}