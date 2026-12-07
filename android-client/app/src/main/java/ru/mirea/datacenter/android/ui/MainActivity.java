package ru.mirea.datacenter.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import ru.mirea.datacenter.android.R;
import ru.mirea.datacenter.android.model.AdminDto.UserView;
import ru.mirea.datacenter.android.model.AuthDto.RefreshRequest;
import ru.mirea.datacenter.android.util.Formatters;

public class MainActivity extends BaseActivity {

    private TextView textUser;
    private TextView textRole;
    private Button buttonUsers;
    private Button buttonAudit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) {
            return;
        }
        setContentView(R.layout.activity_main);
        textUser = findViewById(R.id.textUser);
        textRole = findViewById(R.id.textRole);
        buttonUsers = findViewById(R.id.buttonUsers);
        buttonAudit = findViewById(R.id.buttonAudit);

        findViewById(R.id.buttonAnalytics).setOnClickListener(v -> open(AnalyticsActivity.class));
        findViewById(R.id.buttonVps).setOnClickListener(v -> open(VpsListActivity.class));
        findViewById(R.id.buttonDataCenters).setOnClickListener(v -> open(DataCentersActivity.class));
        buttonUsers.setOnClickListener(v -> open(UsersActivity.class));
        buttonAudit.setOnClickListener(v -> open(AuditActivity.class));
        findViewById(R.id.buttonChangePassword).setOnClickListener(v -> open(ChangePasswordActivity.class));
        findViewById(R.id.buttonLogout).setOnClickListener(v -> logout());
        bind();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isFinishing() || !session().isLoggedIn()) {
            return;
        }
        api().me().enqueue(cb(user -> {
            session().setUser(user);
            bind();
        }, (message, code) -> {
        }));
    }

    private void bind() {
        UserView user = session().getUser();
        if (user == null) {
            return;
        }
        textUser.setText(user.name + " (" + user.username + ")");
        textRole.setText("Роль: " + Formatters.role(user.role));
        int adminVisibility = session().isAdmin() ? View.VISIBLE : View.GONE;
        buttonUsers.setVisibility(adminVisibility);
        buttonAudit.setVisibility(adminVisibility);
    }

    private void open(Class<?> target) {
        startActivity(new Intent(this, target));
    }

    private void logout() {
        String refresh = session().getRefreshToken();
        if (refresh == null) {
            session().clear();
            goToLogin(false);
            return;
        }
        api().logout(new RefreshRequest(refresh)).enqueue(cb(
                body -> {
                    session().clear();
                    goToLogin(false);
                },
                (message, code) -> {
                    session().clear();
                    goToLogin(false);
                }));
    }
}
