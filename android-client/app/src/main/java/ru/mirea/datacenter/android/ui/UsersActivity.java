package ru.mirea.datacenter.android.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.regex.Pattern;

import ru.mirea.datacenter.android.R;
import ru.mirea.datacenter.android.model.AdminDto.UserRequest;
import ru.mirea.datacenter.android.model.AdminDto.UserView;
import ru.mirea.datacenter.android.ui.adapter.SimpleListAdapter;
import ru.mirea.datacenter.android.util.Formatters;
import ru.mirea.datacenter.android.util.Options;
import ru.mirea.datacenter.android.util.UiUtil;

public class UsersActivity extends BaseActivity {

    private static final int PAGE_SIZE = 20;
    private static final Pattern LOGIN = Pattern.compile("^[A-Za-z0-9._-]{3,64}$");

    private SwipeRefreshLayout swipe;
    private TextView textEmpty;
    private PagerBar pager;
    private SimpleListAdapter<UserView> adapter;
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
        setContentView(R.layout.activity_users);
        setTitle(R.string.title_users);
        enableBack();

        swipe = findViewById(R.id.swipe);
        textEmpty = findViewById(R.id.textEmpty);
        RecyclerView recycler = findViewById(R.id.recycler);
        FloatingActionButton fab = findViewById(R.id.fabAdd);

        adapter = new SimpleListAdapter<>(R.layout.item_row, this::bind, item -> showDialog(item));
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);
        pager = new PagerBar(findViewById(R.id.pagerBar), this::load);

        swipe.setOnRefreshListener(() -> load(page));
        fab.setOnClickListener(v -> showDialog(null));
        load(0);
    }

    private void bind(View view, UserView user) {
        ((TextView) view.findViewById(R.id.textTitle)).setText(user.name + " (" + user.username + ")");
        ((TextView) view.findViewById(R.id.textSubtitle)).setText(
                Formatters.role(user.role) + " · " + (user.active ? "активен" : "отключён")
                        + (user.mustChangePassword ? " · нужна смена пароля" : ""));
        view.setAlpha(user.active ? 1f : 0.6f);
    }

    private void load(int target) {
        page = target;
        swipe.setRefreshing(true);
        api().users(page, PAGE_SIZE).enqueue(cb(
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

    private void showDialog(final UserView existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_user, null);
        final EditText inputName = view.findViewById(R.id.inputName);
        final EditText inputUsername = view.findViewById(R.id.inputUsername);
        final Spinner spinnerRole = view.findViewById(R.id.spinnerRole);
        final CheckBox checkActive = view.findViewById(R.id.checkActive);
        UiUtil.setSpinner(spinnerRole, Options.roleLabels(Options.ROLE));
        if (existing != null) {
            inputName.setText(existing.name);
            inputUsername.setText(existing.username);
            spinnerRole.setSelection(Options.indexOf(Options.ROLE, existing.role));
            checkActive.setChecked(existing.active);
        } else {
            checkActive.setChecked(true);
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(existing == null ? "Новый пользователь" : "Изменить пользователя")
                .setView(view)
                .setPositiveButton("Сохранить", (d, w) -> {
                    UserRequest request = new UserRequest();
                    request.name = inputName.getText().toString().trim();
                    request.username = inputUsername.getText().toString().trim();
                    request.role = Options.ROLE[spinnerRole.getSelectedItemPosition()];
                    request.active = checkActive.isChecked();
                    if (request.name.isEmpty() || request.name.length() > 120) {
                        toast("Имя обязательно, до 120 символов");
                        return;
                    }
                    if (!LOGIN.matcher(request.username).matches()) {
                        toast("Логин: 3–64 символа, буквы, цифры и . _ -");
                        return;
                    }
                    save(existing, request);
                })
                .setNegativeButton("Отмена", null);
        if (existing != null) {
            builder.setNeutralButton("Сбросить пароль", (d, w) -> UiUtil.confirm(this,
                    "Сбросить пароль пользователя " + existing.username + "?", () -> resetPassword(existing)));
        }
        builder.show();
    }

    private void save(UserView existing, UserRequest request) {
        if (existing == null) {
            api().createUser(request).enqueue(cb(created -> {
                load(page);
                if (created.temporaryPassword != null) {
                    UiUtil.showSecret(this, "Пользователь создан", created.username, created.temporaryPassword);
                }
            }));
        } else {
            api().updateUser(existing.id, request).enqueue(cb(updated -> load(page)));
        }
    }

    private void resetPassword(final UserView user) {
        api().resetPassword(user.id).enqueue(cb(result ->
                UiUtil.showSecret(this, "Пароль сброшен", user.username, result.temporaryPassword)));
    }
}
