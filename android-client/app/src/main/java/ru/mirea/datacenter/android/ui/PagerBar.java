package ru.mirea.datacenter.android.ui;

import android.view.View;
import android.widget.TextView;

import ru.mirea.datacenter.android.R;

public class PagerBar {

    public interface OnPage {
        void go(int page);
    }

    private final View prev;
    private final View next;
    private final TextView label;
    private int page;
    private int totalPages;

    public PagerBar(View root, final OnPage listener) {
        prev = root.findViewById(R.id.pagerPrev);
        next = root.findViewById(R.id.pagerNext);
        label = root.findViewById(R.id.pagerLabel);
        prev.setOnClickListener(v -> {
            if (page > 0) {
                listener.go(page - 1);
            }
        });
        next.setOnClickListener(v -> {
            if (page + 1 < totalPages) {
                listener.go(page + 1);
            }
        });
    }

    public void update(int page, int totalPages, long total) {
        this.page = page;
        this.totalPages = totalPages;
        prev.setEnabled(page > 0);
        next.setEnabled(page + 1 < totalPages);
        label.setText("Стр. " + (page + 1) + " из " + Math.max(totalPages, 1) + " · записей: " + total);
    }
}
