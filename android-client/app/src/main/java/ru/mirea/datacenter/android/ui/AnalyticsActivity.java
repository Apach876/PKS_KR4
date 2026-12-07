package ru.mirea.datacenter.android.ui;

import android.os.Bundle;
import android.widget.LinearLayout;

import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import java.util.List;
import java.util.Locale;

import ru.mirea.datacenter.android.R;
import ru.mirea.datacenter.android.model.StatsDto.KeyCount;
import ru.mirea.datacenter.android.model.StatsDto.Summary;
import ru.mirea.datacenter.android.util.Formatters;
import ru.mirea.datacenter.android.util.UiUtil;

public class AnalyticsActivity extends BaseActivity {

    private SwipeRefreshLayout swipe;
    private LinearLayout content;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) {
            return;
        }
        setContentView(R.layout.activity_analytics);
        setTitle(R.string.title_analytics);
        enableBack();
        swipe = findViewById(R.id.swipe);
        content = findViewById(R.id.content);
        swipe.setOnRefreshListener(this::load);
        load();
    }

    private void load() {
        swipe.setRefreshing(true);
        api().summary().enqueue(cb(
                summary -> {
                    swipe.setRefreshing(false);
                    render(summary);
                },
                (message, code) -> {
                    swipe.setRefreshing(false);
                    toast(message);
                }));
    }

    private void render(Summary s) {
        content.removeAllViews();
        UiUtil.addKeyValue(content, "Всего записей", String.valueOf(s.total));
        UiUtil.addKeyValue(content, "Активных", String.valueOf(s.active));
        UiUtil.addKeyValue(content, "В архиве", String.valueOf(s.archived));
        UiUtil.addKeyValue(content, "С резервным копированием", String.valueOf(s.backupEnabledCount));
        UiUtil.addKeyValue(content, "Среднее число ядер", String.format(Locale.US, "%.1f", s.avgCoreCount));

        content.addView(UiUtil.header(this, "По дата-центрам"));
        addGroup(s.byDataCenter, 0);
        content.addView(UiUtil.header(this, "По статусу"));
        addGroup(s.byStatus, 1);
        content.addView(UiUtil.header(this, "По уровню риска"));
        addGroup(s.byRisk, 2);
    }

    private void addGroup(List<KeyCount> rows, int kind) {
        if (rows == null || rows.isEmpty()) {
            UiUtil.addKeyValue(content, "Нет данных", "");
            return;
        }
        for (KeyCount row : rows) {
            String label = row.key;
            if (kind == 1) {
                label = Formatters.status(row.key);
            } else if (kind == 2) {
                label = Formatters.risk(row.key);
            }
            UiUtil.addKeyValue(content, label, String.valueOf(row.count));
        }
    }
}
