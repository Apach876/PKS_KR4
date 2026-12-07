package ru.mirea.datacenter.android.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Spinner;
import android.widget.TextView;

import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

import ru.mirea.datacenter.android.R;
import ru.mirea.datacenter.android.model.RefDto.DataCenterView;
import ru.mirea.datacenter.android.model.VpsDto.VpsRequest;
import ru.mirea.datacenter.android.model.VpsDto.VpsView;
import ru.mirea.datacenter.android.util.Formatters;
import ru.mirea.datacenter.android.util.Options;
import ru.mirea.datacenter.android.util.UiUtil;

public class VpsFormActivity extends BaseActivity {

    public static final String EXTRA_ID = "id";

    private TextInputEditText inputExternalId;
    private TextInputEditText inputName;
    private TextInputEditText inputCores;
    private TextInputEditText inputTags;
    private Spinner spinnerOs;
    private Spinner spinnerStatus;
    private Spinner spinnerCenter;
    private CheckBox checkBackup;
    private TextView textError;
    private Button buttonSave;
    private View progress;

    private final List<DataCenterView> centers = new ArrayList<>();
    private String editId;
    private VpsView editing;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) {
            return;
        }
        if (!session().canEdit()) {
            toast("Недостаточно прав");
            finish();
            return;
        }
        setContentView(R.layout.activity_vps_form);
        enableBack();
        editId = getIntent().getStringExtra(EXTRA_ID);
        setTitle(editId == null ? R.string.title_vps_new : R.string.title_vps_edit);

        inputExternalId = findViewById(R.id.inputExternalId);
        inputName = findViewById(R.id.inputName);
        inputCores = findViewById(R.id.inputCores);
        inputTags = findViewById(R.id.inputTags);
        spinnerOs = findViewById(R.id.spinnerOs);
        spinnerStatus = findViewById(R.id.spinnerStatus);
        spinnerCenter = findViewById(R.id.spinnerCenter);
        checkBackup = findViewById(R.id.checkBackup);
        textError = findViewById(R.id.textError);
        buttonSave = findViewById(R.id.buttonSave);
        progress = findViewById(R.id.progress);

        UiUtil.setSpinner(spinnerOs, Options.OS);
        UiUtil.setSpinner(spinnerStatus, Options.statusLabels(Options.STATUS));
        buttonSave.setOnClickListener(v -> save());
        setLoading(true);
        loadCenters();
    }

    private void loadCenters() {
        api().dataCenters(true).enqueue(cb(
                list -> {
                    centers.clear();
                    centers.addAll(list);
                    if (editId == null) {
                        bindCenters(null);
                        setLoading(false);
                    } else {
                        loadVps();
                    }
                },
                (message, code) -> {
                    setLoading(false);
                    showError(message);
                }));
    }

    private void loadVps() {
        api().getVps(editId).enqueue(cb(
                vps -> {
                    editing = vps;
                    if (vps.dataCenter != null && !containsCenter(vps.dataCenter.id)) {
                        DataCenterView current = new DataCenterView();
                        current.id = vps.dataCenter.id;
                        current.name = vps.dataCenter.name + " (отключён)";
                        centers.add(current);
                    }
                    bindCenters(vps.dataCenter == null ? null : vps.dataCenter.id);
                    fill(vps);
                    setLoading(false);
                },
                (message, code) -> {
                    setLoading(false);
                    showError(message);
                }));
    }

    private boolean containsCenter(String id) {
        for (DataCenterView c : centers) {
            if (c.id.equals(id)) {
                return true;
            }
        }
        return false;
    }

    private void bindCenters(String selectedId) {
        String[] labels = new String[centers.size()];
        int selected = 0;
        for (int i = 0; i < centers.size(); i++) {
            labels[i] = centers.get(i).name;
            if (centers.get(i).id.equals(selectedId)) {
                selected = i;
            }
        }
        UiUtil.setSpinner(spinnerCenter, labels);
        spinnerCenter.setSelection(selected);
    }

    private void fill(VpsView vps) {
        inputExternalId.setText(vps.externalId);
        inputName.setText(vps.name);
        inputCores.setText(String.valueOf(vps.coreCount));
        inputTags.setText(Formatters.joinTags(vps.tags));
        checkBackup.setChecked(vps.backupEnabled);
        spinnerOs.setSelection(Options.indexOf(Options.OS, vps.os));
        spinnerStatus.setSelection(Options.indexOf(Options.STATUS, vps.status));
    }

    private String validate(VpsRequest request, String coresText) {
        if (!Formatters.isValidExternalId(request.externalId)) {
            return "Код: до 64 символов, буквы, цифры и . _ -";
        }
        if (request.name.isEmpty() || request.name.length() > 120) {
            return "Название обязательно, до 120 символов";
        }
        int cores;
        try {
            cores = Integer.parseInt(coresText.trim());
        } catch (NumberFormatException e) {
            return "Число ядер должно быть числом";
        }
        if (cores < 1 || cores > 256) {
            return "Число ядер: от 1 до 256";
        }
        request.coreCount = cores;
        if (request.dataCenterId == null) {
            return "Выберите дата-центр";
        }
        if (request.tags.size() > 20) {
            return "Не более 20 тегов";
        }
        for (String tag : request.tags) {
            if (!Formatters.isValidTag(tag)) {
                return "Недопустимый тег: " + tag;
            }
        }
        return null;
    }

    private void save() {
        VpsRequest request = new VpsRequest();
        request.externalId = String.valueOf(inputExternalId.getText()).trim();
        request.name = String.valueOf(inputName.getText()).trim();
        request.os = Options.OS[spinnerOs.getSelectedItemPosition()];
        request.status = Options.STATUS[spinnerStatus.getSelectedItemPosition()];
        request.backupEnabled = checkBackup.isChecked();
        int centerIndex = spinnerCenter.getSelectedItemPosition();
        request.dataCenterId = centerIndex >= 0 && centerIndex < centers.size() ? centers.get(centerIndex).id : null;
        request.tags = Formatters.parseTags(String.valueOf(inputTags.getText()));
        if (editing != null) {
            request.version = editing.version;
        }

        String problem = validate(request, String.valueOf(inputCores.getText()));
        if (problem != null) {
            showError(problem);
            return;
        }
        showError(null);
        setLoading(true);

        if (editId == null) {
            api().createVps(request).enqueue(cb(this::onSaved, (message, code) -> {
                setLoading(false);
                showError(message);
            }));
        } else {
            api().updateVps(editId, request).enqueue(cb(this::onSaved, (message, code) -> {
                setLoading(false);
                showError(message);
            }));
        }
    }

    private void onSaved(VpsView saved) {
        toast("Сохранено");
        finish();
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        buttonSave.setEnabled(!loading);
    }

    private void showError(String message) {
        if (message == null) {
            textError.setVisibility(View.GONE);
        } else {
            textError.setText(message);
            textError.setVisibility(View.VISIBLE);
        }
    }
}
