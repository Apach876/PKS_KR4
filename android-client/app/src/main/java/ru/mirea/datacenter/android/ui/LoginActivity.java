package ru.mirea.datacenter.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import com.google.android.material.textfield.TextInputEditText;

import ru.mirea.datacenter.android.R;
import ru.mirea.datacenter.android.model.AdminDto.UserView;
import ru.mirea.datacenter.android.model.AuthDto.LoginRequest;
import ru.mirea.datacenter.android.model.AuthDto.RefreshRequest;
import ru.mirea.datacenter.android.model.AuthDto.TokenResponse;

public class LoginActivity extends BaseActivity {

    public static final String EXTRA_EXPIRED = "expired";

    private TextInputEditText inputUsername;
    private TextInputEditText inputPassword;
    private TextView textError;
    private Button buttonLogin;
    private View progress;

    @Override
    protected boolean requiresSession() {
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        inputUsername = findViewById(R.id.inputUsername);
        inputPassword = findViewById(R.id.inputPassword);
        textError = findViewById(R.id.textError);
        buttonLogin = findViewById(R.id.buttonLogin);
        progress = findViewById(R.id.progress);

        buttonLogin.setOnClickListener(v -> login());

        boolean expired = getIntent().getBooleanExtra(EXTRA_EXPIRED, false);
        if (expired) {
            showError("Сессия истекла. Войдите снова.");
        } else if (session().hasRefreshToken()) {
            restoreSession();
        }
    }

    private void login() {
        String username = String.valueOf(inputUsername.getText()).trim();
        String password = String.valueOf(inputPassword.getText());
        if (username.isEmpty() || password.isEmpty()) {
            showError("Введите логин и пароль");
            return;
        }
        showError(null);
        setLoading(true);
        api().login(new LoginRequest(username, password)).enqueue(cb(
                this::onTokens,
                (message, code) -> {
                    setLoading(false);
                    showError(code == 401 ? "Неверный логин или пароль" : message);
                }));
    }

    private void restoreSession() {
        String refresh = session().getRefreshToken();
        if (refresh == null) {
            return;
        }
        setLoading(true);
        api().refresh(new RefreshRequest(refresh)).enqueue(cb(
                this::onTokens,
                (message, code) -> {
                    setLoading(false);
                    if (code == 400 || code == 401 || code == 403) {
                        session().clear();
                    } else {
                        showError(message);
                    }
                }));
    }

    private void onTokens(TokenResponse tokens) {
        session().setTokens(tokens.accessToken, tokens.refreshToken);
        api().me().enqueue(cb(
                user -> {
                    session().setUser(user);
                    inputPassword.setText("");
                    openNext(user);
                },
                (message, code) -> {
                    setLoading(false);
                    session().clear();
                    showError(message);
                }));
    }

    private void openNext(UserView user) {
        Intent intent;
        if (user.mustChangePassword) {
            intent = new Intent(this, ChangePasswordActivity.class);
            intent.putExtra(ChangePasswordActivity.EXTRA_FORCED, true);
        } else {
            intent = new Intent(this, MainActivity.class);
        }
        startActivity(intent);
        finish();
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        buttonLogin.setEnabled(!loading);
        inputUsername.setEnabled(!loading);
        inputPassword.setEnabled(!loading);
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
