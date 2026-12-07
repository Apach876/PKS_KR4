package ru.mirea.datacenter.android.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class SimpleListAdapter<T> extends RecyclerView.Adapter<SimpleListAdapter.Holder> {

    public interface Binder<T> {
        void bind(View view, T item);
    }

    public interface OnClick<T> {
        void onClick(T item);
    }

    private final int layout;
    private final Binder<T> binder;
    private final OnClick<T> onClick;
    private final List<T> items = new ArrayList<>();

    public SimpleListAdapter(int layout, Binder<T> binder, OnClick<T> onClick) {
        this.layout = layout;
        this.binder = binder;
        this.onClick = onClick;
    }

    public void setItems(List<T> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    public List<T> getItems() {
        return items;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        final T item = items.get(position);
        binder.bind(holder.itemView, item);
        if (onClick != null) {
            holder.itemView.setOnClickListener(v -> onClick.onClick(item));
        } else {
            holder.itemView.setOnClickListener(null);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class Holder extends RecyclerView.ViewHolder {
        public Holder(@NonNull View itemView) {
            super(itemView);
        }
    }
}
