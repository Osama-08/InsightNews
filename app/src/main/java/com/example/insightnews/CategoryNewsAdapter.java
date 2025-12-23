package com.example.insightnews;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class CategoryNewsAdapter extends RecyclerView.Adapter<CategoryNewsAdapter.CategoryViewHolder> {
    private Context context;
    private List<CategoryNews> categories;

    public CategoryNewsAdapter(Context context, List<CategoryNews> categories) {
        this.context = context;
        this.categories = categories;
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.category_news_container, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        CategoryNews category = categories.get(position);
        holder.categoryTitle.setText(category.getCategoryName());
        
        // Setup the news adapter for this category
        NewsAdapter newsAdapter = new NewsAdapter(context, category.getArticles());
        holder.newsRecyclerView.setLayoutManager(new LinearLayoutManager(context));
        holder.newsRecyclerView.setAdapter(newsAdapter);
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    public void updateCategories(List<CategoryNews> newCategories) {
        this.categories = newCategories;
        notifyDataSetChanged();
    }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {
        TextView categoryTitle;
        RecyclerView newsRecyclerView;

        CategoryViewHolder(View itemView) {
            super(itemView);
            categoryTitle = itemView.findViewById(R.id.categoryTitle);
            newsRecyclerView = itemView.findViewById(R.id.newsRecyclerView);
        }
    }
} 