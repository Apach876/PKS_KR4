package ru.mirea.datacenter.android.ui;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import java.io.IOException;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import ru.mirea.datacenter.android.R;
import ru.mirea.datacenter.android.model.VpsDto.ImportApplyRequest;
import ru.mirea.datacenter.android.model.VpsDto.ImportPreview;
import ru.mirea.datacenter.android.model.VpsDto.RowError;
import ru.mirea.datacenter.android.util.FileUtil;

public class ImportActivity extends BaseActivity {

    private static final MediaType CSV = MediaType.parse("text/csv");
    private static final MediaType TEXT = MediaType.parse("text/plain");

    private TextView textFile;
    private TextView textResult;
    private TextView textErrors;
    private RadioButton radioNew;
    private Button buttonCheck;
    private Button buttonApply;
    private View progress;

    private Uri fileUri;
    private String fileName;
    private ImportPreview preview;
    private String previewMode;

    private final ActivityResultLauncher<String[]> picker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(),
            uri -> {
                if (uri != null) {
                    fileUri = uri;
                    fileName = FileUtil.displayName(getContentResolver(), uri);
                    textFile.setText("Файл: " + fileName);
                    resetPreview();
                    buttonCheck.setEnabled(true);
                }
            });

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
        setContentView(R.layout.activity_import);
        setTitle(R.string.title_import);
        enableBack();

        textFile = findViewById(R.id.textFile);
        textResult = findViewById(R.id.textResult);
        textErrors = findViewById(R.id.textErrors);
        radioNew = findViewById(R.id.radioNew);
        buttonCheck = findViewById(R.id.buttonCheck);
        buttonApply = findViewById(R.id.buttonApply);
        progress = findViewById(R.id.progress);

        findViewById(R.id.buttonPick).setOnClickListener(v -> picker.launch(new String[]{
                "text/csv", "text/comma-separated-values", "application/csv", "text/plain", "application/vnd.ms-excel"}));
        buttonCheck.setOnClickListener(v -> check());
        buttonApply.setOnClickListener(v -> apply());
        findViewById(R.id.radioNew).setOnClickListener(v -> resetPreview());
        findViewById(R.id.radioUpdate).setOnClickListener(v -> resetPreview());
        buttonCheck.setEnabled(false);
        buttonApply.setEnabled(false);
    }

    private String mode() {
        return radioNew.isChecked() ? "NEW_ONLY" : "UPDATE_BY_EXTERNAL_ID";
    }

    private void resetPreview() {
        preview = null;
        buttonApply.setEnabled(false);
        textResult.setVisibility(View.GONE);
        textErrors.setVisibility(View.GONE);
    }

    private void check() {
        if (fileUri == null) {
            return;
        }
        final String mode = mode();
        setLoading(true);
        resetPreview();
        final Uri uri = fileUri;
        FileUtil.IO.execute(() -> {
            try {
                final byte[] bytes = FileUtil.readAll(getContentResolver(), uri);
                runOnUiThread(() -> {
                    if (!alive()) {
                        return;
                    }
                    MultipartBody.Part part = MultipartBody.Part.createFormData(
                            "file", fileName, RequestBody.create(bytes, CSV));
                    api().importPreview(part, RequestBody.create(mode, TEXT)).enqueue(cb(
                            result -> {
                                setLoading(false);
                                showPreview(result, mode);
                            },
                            (message, code) -> {
                                setLoading(false);
                                toast(message);
                            }));
                });
            } catch (IOException e) {
                runOnUiThread(() -> {
                    setLoading(false);
                    toast("Не удалось прочитать файл: " + e.getMessage());
                });
            }
        });
    }

    private void showPreview(ImportPreview result, String mode) {
        preview = result;
        previewMode = mode;
        textResult.setVisibility(View.VISIBLE);
        textResult.setText("Корректных строк: " + result.validRows + "\nС ошибками: " + result.invalidRows);
        if (result.errors != null && !result.errors.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (RowError e : result.errors) {
                sb.append("Строка ").append(e.row).append(": ").append(e.message).append("\n");
            }
            textErrors.setText(sb.toString().trim());
            textErrors.setVisibility(View.VISIBLE);
        } else {
            textErrors.setVisibility(View.GONE);
        }
        buttonApply.setEnabled(result.invalidRows == 0 && result.validRows > 0);
        if (result.invalidRows > 0) {
            toast("Исправьте ошибки в файле и проверьте его снова");
        }
    }

    private void apply() {
        if (preview == null || preview.invalidRows > 0) {
            return;
        }
        setLoading(true);
        api().importApply(new ImportApplyRequest(preview.importId, previewMode)).enqueue(cb(
                result -> {
                    setLoading(false);
                    resetPreview();
                    textResult.setVisibility(View.VISIBLE);
                    textResult.setText("Импорт выполнен\nСоздано: " + result.created
                            + "\nОбновлено: " + result.updated + "\nПропущено: " + result.skipped);
                },
                (message, code) -> {
                    setLoading(false);
                    toast(message);
                }));
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        buttonCheck.setEnabled(!loading && fileUri != null);
        if (loading) {
            buttonApply.setEnabled(false);
        }
    }
}
