package com.example.insightnews;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder> {
    private List<String> categories;
    private List<String> selectedCategories;

    public CategoryAdapter(List<String> categories, List<String> selectedCategories) {
        this.categories = categories;
        this.selectedCategories = selectedCategories;
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        String category = categories.get(position);
        holder.categoryTextView.setText(category);
        
        // Set selection state
        holder.cardView.setCardBackgroundColor(
            selectedCategories.contains(category) ? 
            0xFFE3F2FD : // Light blue when selected
            0xFFFFFFFF   // White when not selected
        );

        holder.cardView.setOnClickListener(v -> {
            if (selectedCategories.contains(category)) {
                selectedCategories.remove(category);
            } else {
                selectedCategories.add(category);
            }
            notifyItemChanged(position);
        });
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        TextView categoryTextView;

        CategoryViewHolder(View itemView) {
            super(itemView);
            cardView = (CardView) itemView;
            categoryTextView = itemView.findViewById(R.id.categoryTextView);
        }
    }
} 