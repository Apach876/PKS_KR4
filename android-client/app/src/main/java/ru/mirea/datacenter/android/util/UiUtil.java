package ru.mirea.datacenter.android.util;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import ru.mirea.datacenter.android.R;

public final class UiUtil {

    private UiUtil() {
    }

    public static void toast(Context context, String message) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show();
    }

    public static void setSpinner(Spinner spinner, String[] labels) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(spinner.getContext(), android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    public static void confirm(Context context, String message, Runnable onYes) {
        new AlertDialog.Builder(context)
                .setMessage(message)
                .setPositiveButton("Да", (d, w) -> onYes.run())
                .setNegativeButton("Отмена", null)
                .show();
    }

    public static void showSecret(Context context, String title, String login, String password) {
        TextView view = new TextView(context);
        int pad = (int) (20 * context.getResources().getDisplayMetrics().density);
        view.setPadding(pad, pad, pad, 0);
        view.setTextSize(16);
        view.setTextIsSelectable(true);
        view.setText("Логин: " + login + "\nВременный пароль: " + password
                + "\n\nПароль показывается один раз. При первом входе его нужно сменить.");
        new AlertDialog.Builder(context)
                .setTitle(title)
                .setView(view)
                .setPositiveButton("Копировать пароль", (d, w) -> {
                    ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
                    clipboard.setPrimaryClip(ClipData.newPlainText("password", password));
                })
                .setNegativeButton("Закрыть", null)
                .show();
    }

    public static TextView header(Context context, String text) {
        TextView view = new TextView(context);
        int pad = (int) (12 * context.getResources().getDisplayMetrics().density);
        view.setPadding(0, pad, 0, pad / 2);
        view.setTextSize(18);
        view.setText(text);
        view.setTypeface(view.getTypeface(), android.graphics.Typeface.BOLD);
        return view;
    }

    public static void addKeyValue(ViewGroup parent, String key, String value) {
        View row = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_kv, parent, false);
        ((TextView) row.findViewById(R.id.textKey)).setText(key);
        ((TextView) row.findViewById(R.id.textValue)).setText(value);
        parent.addView(row);
    }

    public static void badge(TextView view, String text, int colorRes) {
        view.setText(text);
        view.setTextColor(ContextCompat.getColor(view.getContext(), colorRes));
    }

    public static int statusColor(String status) {
        return "RUNNING".equals(status) ? R.color.ok : R.color.muted;
    }

    public static int riskColor(String risk) {
        if ("HIGH".equals(risk)) {
            return R.color.bad;
        }
        if ("MEDIUM".equals(risk)) {
            return R.color.warn;
        }
        return R.color.ok;
    }
}
