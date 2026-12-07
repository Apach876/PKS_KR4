package ru.mirea.datacenter.android.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.textfield.TextInputEditText;

import ru.mirea.datacenter.android.R;
import ru.mirea.datacenter.android.model.AdminDto.AuditView;
import ru.mirea.datacenter.android.ui.adapter.SimpleListAdapter;
import ru.mirea.datacenter.android.util.Formatters;

public class AuditActivity extends BaseActivity {

    private static final int PAGE_SIZE = 20;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private SwipeRefreshLayout swipe;
    private TextView textEmpty;
    private TextInputEditText inputSearch;
    private PagerBar pager;
    private SimpleListAdapter<AuditView> adapter;
    private int page;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) {
            return;
        }
        if (!session().isAdmin()) {
            toast("Раздел доступен только администратору");
            finish();
            return;
        }
        setContentView(R.layout.activity_audit);
        setTitle(R.string.title_audit);
        enableBack();

        swipe = findViewById(R.id.swipe);
        textEmpty = findViewById(R.id.textEmpty);
        inputSearch = findViewById(R.id.inputSearch);
        RecyclerView recycler = findViewById(R.id.recycler);

        adapter = new SimpleListAdapter<>(R.layout.item_row, this::bind, null);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);
        pager = new PagerBar(findViewById(R.id.pagerBar), this::load);

        swipe.setOnRefreshListener(() -> load(page));
        inputSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                handler.removeCallbacksAndMessages(null);
                handler.postDelayed(() -> load(0), 400);
            }
        });
        load(0);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void bind(View view, AuditView event) {
        ((TextView) view.findViewById(R.id.textTitle)).setText(event.eventType + " · " + event.username);
        String entity = event.entityType == null ? "" : event.entityType + " · ";
        ((TextView) view.findViewById(R.id.textSubtitle)).setText(
                (event.description == null ? "" : event.description + "\n")
                        + entity + Formatters.date(event.createdAt));
    }

    private void load(int target) {
        page = target;
        swipe.setRefreshing(true);
        String query = String.valueOf(inputSearch.getText()).trim();
        api().audit(query.isEmpty() ? null : query, page, PAGE_SIZE).enqueue(cb(
                result -> {
                    swipe.setRefreshing(false);
                    adapter.setItems(result.content);
                    pager.update(result.number, result.totalPages, result.totalElements);
                    textEmpty.setVisibility(result.content.isEmpty() ? View.VISIBLE : View.GONE);
                },
                (message, code) -> {
                    swipe.setRefreshing(false);
                    toast(message);
                }));
    }
}
