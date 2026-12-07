package ru.mirea.datacenter.android.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import ru.mirea.datacenter.android.R;
import ru.mirea.datacenter.android.model.VpsDto.VpsView;
import ru.mirea.datacenter.android.util.Formatters;
import ru.mirea.datacenter.android.util.UiUtil;

public class VpsAdapter extends RecyclerView.Adapter<VpsAdapter.Holder> {

    public interface Listener {
        void onClick(VpsView item);

        void onLongClick(VpsView item);
    }

    private final Listener listener;
    private final List<VpsView> items = new ArrayList<>();
    private final Set<String> selected = new LinkedHashSet<>();

    public VpsAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<VpsView> newItems) {
        items.clear();
        items.addAll(newItems);
        selected.retainAll(idsOf(newItems));
        notifyDataSetChanged();
    }

    public List<VpsView> getItems() {
        return items;
    }

    public void toggle(String id) {
        if (!selected.remove(id)) {
            selected.add(id);
        }
        notifyDataSetChanged();
    }

    public void clearSelection() {
        selected.clear();
        notifyDataSetChanged();
    }

    public int selectedCount() {
        return selected.size();
    }

    public List<String> selectedIds() {
        return new ArrayList<>(selected);
    }

    public String codeOf(String id) {
        for (VpsView v : items) {
            if (v.id.equals(id)) {
                return v.externalId;
            }
        }
        return id;
    }

    private static Set<String> idsOf(List<VpsView> list) {
        Set<String> ids = new LinkedHashSet<>();
        for (VpsView v : list) {
            ids.add(v.id);
        }
        return ids;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_vps, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        final VpsView v = items.get(position);
        h.name.setText(v.name);
        StringBuilder info = new StringBuilder(v.externalId)
                .append(" · ").append(v.os)
                .append(" · ").append(v.coreCount).append(" яд.");
        if (v.dataCenter != null) {
            info.append(" · ").append(v.dataCenter.name);
        }
        h.info.setText(info.toString());
        UiUtil.badge(h.status, Formatters.status(v.status), UiUtil.statusColor(v.status));
        UiUtil.badge(h.risk, Formatters.risk(v.risk), UiUtil.riskColor(v.risk));
        h.tags.setText(v.archived ? "В архиве" : Formatters.joinTags(v.tags));
        h.itemView.setActivated(selected.contains(v.id));
        h.itemView.setAlpha(v.archived ? 0.6f : 1f);
        h.itemView.setOnClickListener(x -> listener.onClick(v));
        h.itemView.setOnLongClickListener(x -> {
            listener.onLongClick(v);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class Holder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView info;
        final TextView status;
        final TextView risk;
        final TextView tags;

        Holder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.textName);
            info = itemView.findViewById(R.id.textInfo);
            status = itemView.findViewById(R.id.textStatus);
            risk = itemView.findViewById(R.id.textRisk);
            tags = itemView.findViewById(R.id.textTags);
        }
    }
}
