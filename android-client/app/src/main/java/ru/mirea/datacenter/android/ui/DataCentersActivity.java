package ru.mirea.datacenter.android.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import ru.mirea.datacenter.android.R;
import ru.mirea.datacenter.android.model.RefDto.DataCenterRequest;
import ru.mirea.datacenter.android.model.RefDto.DataCenterView;
import ru.mirea.datacenter.android.ui.adapter.SimpleListAdapter;

public class DataCentersActivity extends BaseActivity {

    private SwipeRefreshLayout swipe;
    private TextView textEmpty;
    private SimpleListAdapter<DataCenterView> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) {
            return;
        }
        setContentView(R.layout.activity_data_centers);
        setTitle(R.string.title_data_centers);
        enableBack();

        swipe = findViewById(R.id.swipe);
        textEmpty = findViewById(R.id.textEmpty);
        RecyclerView recycler = findViewById(R.id.recycler);
        FloatingActionButton fab = findViewById(R.id.fabAdd);

        adapter = new SimpleListAdapter<>(R.layout.item_row, this::bind, this::onClick);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        swipe.setOnRefreshListener(this::load);
        fab.setVisibility(session().isAdmin() ? View.VISIBLE : View.GONE);
        fab.setOnClickListener(v -> showDialog(null));
        load();
    }

    private void bind(View view, DataCenterView item) {
        ((TextView) view.findViewById(R.id.textTitle)).setText(item.name);
        ((TextView) view.findViewById(R.id.textSubtitle)).setText(
                item.location + " · " + (item.active ? "включён" : "отключён"));
        view.setAlpha(item.active ? 1f : 0.6f);
    }

    private void onClick(DataCenterView item) {
        if (session().isAdmin()) {
            showDialog(item);
        }
    }

    private void load() {
        swipe.setRefreshing(true);
        api().dataCenters(false).enqueue(cb(
                list -> {
                    swipe.setRefreshing(false);
                    adapter.setItems(list);
                    textEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                },
                (message, code) -> {
                    swipe.setRefreshing(false);
                    toast(message);
                }));
    }

    private void showDialog(final DataCenterView existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_datacenter, null);
        final EditText inputName = view.findViewById(R.id.inputName);
        final EditText inputLocation = view.findViewById(R.id.inputLocation);
        final CheckBox checkActive = view.findViewById(R.id.checkActive);
        if (existing != null) {
            inputName.setText(existing.name);
            inputLocation.setText(existing.location);
            checkActive.setChecked(existing.active);
        } else {
            checkActive.setChecked(true);
        }
        new AlertDialog.Builder(this)
                .setTitle(existing == null ? "Новый дата-центр" : "Изменить дата-центр")
                .setView(view)
                .setPositiveButton("Сохранить", (d, w) -> {
                    DataCenterRequest request = new DataCenterRequest();
                    request.name = inputName.getText().toString().trim();
                    request.location = inputLocation.getText().toString().trim();
                    request.active = checkActive.isChecked();
                    if (request.name.isEmpty() || request.name.length() > 120
                            || request.location.isEmpty() || request.location.length() > 200) {
                        toast("Название (до 120) и расположение (до 200) обязательны");
                        return;
                    }
                    if (existing == null) {
                        api().createDataCenter(request).enqueue(cb(result -> load()));
                    } else {
                        api().updateDataCenter(existing.id, request).enqueue(cb(result -> load()));
                    }
                })
                .setNegativeButton("Отмена", null)
                .show();
    }
}
