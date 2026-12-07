package ru.mirea.datacenter.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.view.ActionMode;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ru.mirea.datacenter.android.R;
import ru.mirea.datacenter.android.model.RefDto.DataCenterView;
import ru.mirea.datacenter.android.model.VpsDto.BulkFailure;
import ru.mirea.datacenter.android.model.VpsDto.BulkRequest;
import ru.mirea.datacenter.android.model.VpsDto.BulkResult;
import ru.mirea.datacenter.android.model.VpsDto.VpsView;
import ru.mirea.datacenter.android.ui.adapter.VpsAdapter;
import ru.mirea.datacenter.android.util.FileUtil;
import ru.mirea.datacenter.android.util.Formatters;
import ru.mirea.datacenter.android.util.Options;
import ru.mirea.datacenter.android.util.UiUtil;

public class VpsListActivity extends BaseActivity {

    private static final int PAGE_SIZE = 20;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String, String> filter = new HashMap<>();
    private final List<DataCenterView> centers = new ArrayList<>();

    private VpsAdapter adapter;
    private PagerBar pager;
    private SwipeRefreshLayout swipe;
    private TextView textEmpty;
    private TextView textFilterInfo;
    private TextInputEditText inputSearch;
    private ActionMode actionMode;
    private int page;
    private boolean loaded;

    private final ActivityResultLauncher<String> createDocument = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("text/csv"),
            uri -> {
                if (uri != null) {
                    export(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) {
            return;
        }
        setContentView(R.layout.activity_vps_list);
        setTitle(R.string.title_vps);
        enableBack();

        filter.put("archived", "false");

        swipe = findViewById(R.id.swipe);
        textEmpty = findViewById(R.id.textEmpty);
        textFilterInfo = findViewById(R.id.textFilterInfo);
        inputSearch = findViewById(R.id.inputSearch);
        RecyclerView recycler = findViewById(R.id.recycler);
        FloatingActionButton fab = findViewById(R.id.fabAdd);

        adapter = new VpsAdapter(new VpsAdapter.Listener() {
            @Override
            public void onClick(VpsView item) {
                if (actionMode != null) {
                    toggle(item);
                } else {
                    Intent intent = new Intent(VpsListActivity.this, VpsDetailActivity.class);
                    intent.putExtra(VpsDetailActivity.EXTRA_ID, item.id);
                    startActivity(intent);
                }
            }

            @Override
            public void onLongClick(VpsView item) {
                if (!session().canEdit()) {
                    return;
                }
                if (actionMode == null) {
                    actionMode = startSupportActionMode(actionCallback);
                }
                toggle(item);
            }
        });
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        pager = new PagerBar(findViewById(R.id.pagerBar), this::load);
        swipe.setOnRefreshListener(() -> load(page));

        fab.setVisibility(session().canEdit() ? View.VISIBLE : View.GONE);
        fab.setOnClickListener(v -> startActivity(new Intent(this, VpsFormActivity.class)));
        findViewById(R.id.buttonFilter).setOnClickListener(v -> showFilterDialog());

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
                handler.postDelayed(() -> {
                    filter.put("q", s.toString().trim());
                    load(0);
                }, 400);
            }
        });

        loadCenters();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isFinishing() || !session().isLoggedIn()) {
            return;
        }
        load(loaded ? page : 0);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_vps_list, menu);
        menu.findItem(R.id.action_import).setVisible(session().canEdit());
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_import) {
            startActivity(new Intent(this, ImportActivity.class));
            return true;
        }
        if (item.getItemId() == R.id.action_export) {
            createDocument.launch("vps.csv");
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private Map<String, String> params(boolean paged) {
        Map<String, String> map = new HashMap<>();
        for (Map.Entry<String, String> e : filter.entrySet()) {
            String value = e.getValue();
            if (value == null || value.isEmpty()) {
                continue;
            }
            if ("archived".equals(e.getKey()) && "all".equals(value)) {
                continue;
            }
            map.put(e.getKey(), value);
        }
        if (paged) {
            map.put("sort", "createdAt,desc");
            map.put("page", String.valueOf(page));
            map.put("size", String.valueOf(PAGE_SIZE));
        }
        return map;
    }

    private void load(int targetPage) {
        page = targetPage;
        swipe.setRefreshing(true);
        api().listVps(params(true)).enqueue(cb(
                result -> {
                    swipe.setRefreshing(false);
                    loaded = true;
                    adapter.setItems(result.content);
                    pager.update(result.number, result.totalPages, result.totalElements);
                    textEmpty.setVisibility(result.content.isEmpty() ? View.VISIBLE : View.GONE);
                    updateFilterInfo();
                },
                (message, code) -> {
                    swipe.setRefreshing(false);
                    toast(message);
                }));
    }

    private void loadCenters() {
        api().dataCenters(false).enqueue(cb(list -> {
            centers.clear();
            centers.addAll(list);
        }, (message, code) -> {
        }));
    }

    private void updateFilterInfo() {
        List<String> parts = new ArrayList<>();
        if (!isEmpty("status")) {
            parts.add(Formatters.status(filter.get("status")));
        }
        if (!isEmpty("os")) {
            parts.add(filter.get("os"));
        }
        if (!isEmpty("risk")) {
            parts.add(Formatters.risk(filter.get("risk")));
        }
        if (!isEmpty("backup")) {
            parts.add("true".equals(filter.get("backup")) ? "с бэкапом" : "без бэкапа");
        }
        if (!isEmpty("dataCenterId")) {
            parts.add("дата-центр выбран");
        }
        String archived = filter.get("archived");
        if ("true".equals(archived)) {
            parts.add("архивные");
        } else if ("all".equals(archived)) {
            parts.add("все записи");
        }
        if (parts.isEmpty()) {
            textFilterInfo.setVisibility(View.GONE);
        } else {
            textFilterInfo.setVisibility(View.VISIBLE);
            textFilterInfo.setText("Фильтры: " + String.join(", ", parts));
        }
    }

    private boolean isEmpty(String key) {
        String value = filter.get(key);
        return value == null || value.isEmpty();
    }

    private void showFilterDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_filter, null);
        Spinner spinnerStatus = view.findViewById(R.id.spinnerStatus);
        Spinner spinnerOs = view.findViewById(R.id.spinnerOs);
        Spinner spinnerRisk = view.findViewById(R.id.spinnerRisk);
        Spinner spinnerBackup = view.findViewById(R.id.spinnerBackup);
        Spinner spinnerArchived = view.findViewById(R.id.spinnerArchived);
        Spinner spinnerCenter = view.findViewById(R.id.spinnerCenter);

        final String[] statusValues = Options.withAny(Options.STATUS);
        final String[] osValues = Options.withAny(Options.OS);
        final String[] riskValues = Options.withAny(Options.RISK);
        final String[] backupValues = {"", "true", "false"};
        final String[] archivedValues = {"false", "true", "all"};
        final String[] centerValues = new String[centers.size() + 1];
        String[] centerLabels = new String[centers.size() + 1];
        centerValues[0] = "";
        centerLabels[0] = "Любой";
        for (int i = 0; i < centers.size(); i++) {
            centerValues[i + 1] = centers.get(i).id;
            centerLabels[i + 1] = centers.get(i).name;
        }

        UiUtil.setSpinner(spinnerStatus, Options.statusLabels(statusValues));
        UiUtil.setSpinner(spinnerOs, Options.plainLabels(osValues));
        UiUtil.setSpinner(spinnerRisk, Options.riskLabels(riskValues));
        UiUtil.setSpinner(spinnerBackup, new String[]{"Любое", "С бэкапом", "Без бэкапа"});
        UiUtil.setSpinner(spinnerArchived, new String[]{"Активные", "Архивные", "Все"});
        UiUtil.setSpinner(spinnerCenter, centerLabels);

        spinnerStatus.setSelection(Options.indexOf(statusValues, valueOf("status")));
        spinnerOs.setSelection(Options.indexOf(osValues, valueOf("os")));
        spinnerRisk.setSelection(Options.indexOf(riskValues, valueOf("risk")));
        spinnerBackup.setSelection(Options.indexOf(backupValues, valueOf("backup")));
        spinnerArchived.setSelection(Options.indexOf(archivedValues, valueOf("archived")));
        spinnerCenter.setSelection(Options.indexOf(centerValues, valueOf("dataCenterId")));

        new AlertDialog.Builder(this)
                .setTitle("Фильтр")
                .setView(view)
                .setPositiveButton("Применить", (d, w) -> {
                    filter.put("status", statusValues[spinnerStatus.getSelectedItemPosition()]);
                    filter.put("os", osValues[spinnerOs.getSelectedItemPosition()]);
                    filter.put("risk", riskValues[spinnerRisk.getSelectedItemPosition()]);
                    filter.put("backup", backupValues[spinnerBackup.getSelectedItemPosition()]);
                    filter.put("archived", archivedValues[spinnerArchived.getSelectedItemPosition()]);
                    filter.put("dataCenterId", centerValues[spinnerCenter.getSelectedItemPosition()]);
                    load(0);
                })
                .setNeutralButton("Сбросить", (d, w) -> {
                    String q = filter.get("q");
                    filter.clear();
                    filter.put("archived", "false");
                    if (q != null) {
                        filter.put("q", q);
                    }
                    load(0);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private String valueOf(String key) {
        String value = filter.get(key);
        return value == null ? "" : value;
    }

    private void toggle(VpsView item) {
        adapter.toggle(item.id);
        int count = adapter.selectedCount();
        if (count == 0) {
            if (actionMode != null) {
                actionMode.finish();
            }
        } else if (actionMode != null) {
            actionMode.setTitle("Выбрано: " + count);
        }
    }

    private final ActionMode.Callback actionCallback = new ActionMode.Callback() {
        @Override
        public boolean onCreateActionMode(ActionMode mode, Menu menu) {
            mode.getMenuInflater().inflate(R.menu.menu_bulk, menu);
            return true;
        }

        @Override
        public boolean onPrepareActionMode(ActionMode mode, Menu menu) {
            return false;
        }

        @Override
        public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
            int id = item.getItemId();
            if (id == R.id.bulk_archive) {
                runBulk("ARCHIVE", null);
            } else if (id == R.id.bulk_restore) {
                runBulk("RESTORE", null);
            } else if (id == R.id.bulk_status) {
                askStatus();
            } else if (id == R.id.bulk_add_tag) {
                askTag("ADD_TAG", "Добавить тег");
            } else if (id == R.id.bulk_remove_tag) {
                askTag("REMOVE_TAG", "Удалить тег");
            } else {
                return false;
            }
            return true;
        }

        @Override
        public void onDestroyActionMode(ActionMode mode) {
            adapter.clearSelection();
            actionMode = null;
        }
    };

    private void askStatus() {
        final String[] values = Options.STATUS;
        String[] labels = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            labels[i] = Formatters.status(values[i]);
        }
        new AlertDialog.Builder(this)
                .setTitle("Новый статус")
                .setItems(labels, (d, which) -> runBulk("SET_STATUS", values[which]))
                .show();
    }

    private void askTag(final String action, String title) {
        final EditText input = new EditText(this);
        input.setHint("Тег");
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(input)
                .setPositiveButton("Применить", (d, w) -> {
                    String tag = input.getText().toString().trim().toLowerCase();
                    if (!Formatters.isValidTag(tag)) {
                        toast("Тег: до 40 символов, буквы, цифры и . _ : -");
                        return;
                    }
                    runBulk(action, tag);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void runBulk(String action, String value) {
        final List<String> ids = adapter.selectedIds();
        if (ids.isEmpty()) {
            return;
        }
        final Map<String, String> codes = new HashMap<>();
        for (String id : ids) {
            codes.put(id, adapter.codeOf(id));
        }
        swipe.setRefreshing(true);
        api().bulk(new BulkRequest(ids, action, value)).enqueue(cb(
                result -> {
                    if (actionMode != null) {
                        actionMode.finish();
                    }
                    showBulkResult(result, codes);
                    load(page);
                },
                (message, code) -> {
                    swipe.setRefreshing(false);
                    toast(message);
                }));
    }

    private void showBulkResult(BulkResult result, Map<String, String> codes) {
        StringBuilder sb = new StringBuilder();
        sb.append("Успешно: ").append(result.succeeded.size())
                .append("\nС ошибкой: ").append(result.failed.size());
        for (BulkFailure failure : result.failed) {
            String code = codes.get(failure.id);
            sb.append("\n• ").append(code == null ? failure.id : code).append(": ").append(failure.message);
        }
        new AlertDialog.Builder(this)
                .setTitle("Результат операции")
                .setMessage(sb.toString())
                .setPositiveButton("Закрыть", null)
                .show();
    }

    private void export(final android.net.Uri uri) {
        swipe.setRefreshing(true);
        api().exportCsv(params(false)).enqueue(cb(
                body -> FileUtil.IO.execute(() -> {
                    boolean ok = true;
                    try (InputStream in = body.byteStream()) {
                        FileUtil.write(getContentResolver(), uri, in);
                    } catch (IOException e) {
                        ok = false;
                    }
                    final boolean success = ok;
                    runOnUiThread(() -> {
                        swipe.setRefreshing(false);
                        toast(success ? "Файл сохранён" : "Не удалось сохранить файл");
                    });
                }),
                (message, code) -> {
                    swipe.setRefreshing(false);
                    toast(message);
                }));
    }
}
