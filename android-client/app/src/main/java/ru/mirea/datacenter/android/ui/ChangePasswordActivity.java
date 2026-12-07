package ru.mirea.datacenter.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;

import com.google.android.material.textfield.TextInputEditText;

import ru.mirea.datacenter.android.R;
import ru.mirea.datacenter.android.model.AuthDto.ChangePasswordRequest;
import ru.mirea.datacenter.android.model.AuthDto.RefreshRequest;
import ru.mirea.datacenter.android.util.PasswordRules;

public class ChangePasswordActivity extends BaseActivity {

    public static final String EXTRA_FORCED = "forced";

    private TextInputEditText inputCurrent;
    private TextInputEditText inputNew;
    private TextInputEditText inputConfirm;
    private TextView textError;
    private Button buttonSave;
    private View progress;
    private boolean forced;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) {
            return;
        }
        setContentView(R.layout.activity_change_password);
        forced = getIntent().getBooleanExtra(EXTRA_FORCED, false);

        inputCurrent = findViewById(R.id.inputCurrent);
        inputNew = findViewById(R.id.inputNew);
        inputConfirm = findViewById(R.id.inputConfirm);
        textError = findViewById(R.id.textError);
        buttonSave = findViewById(R.id.buttonSave);
        progress = findViewById(R.id.progress);
        Button buttonLogout = findViewById(R.id.buttonLogout);
        TextView textHint = findViewById(R.id.textHint);

        if (forced) {
            textHint.setVisibility(View.VISIBLE);
            buttonLogout.setVisibility(View.VISIBLE);
            getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
                @Override
                public void handleOnBackPressed() {
                    toast("Сначала смените временный пароль");
                }
            });
        } else {
            enableBack();
        }

        buttonSave.setOnClickListener(v -> save());
        buttonLogout.setOnClickListener(v -> logout());
    }

    private void save() {
        String current = String.valueOf(inputCurrent.getText());
        String next = String.valueOf(inputNew.getText());
        String confirm = String.valueOf(inputConfirm.getText());
        String username = session().getUser().username;

        String problem = null;
        if (current.isEmpty()) {
            problem = "Введите текущий пароль";
        } else if (!next.equals(confirm)) {
            problem = "Новые пароли не совпадают";
        } else if (next.equals(current)) {
            problem = "Новый пароль должен отличаться от текущего";
        } else {
            problem = PasswordRules.describe(next, username);
        }
        if (problem != null) {
            showError(problem);
            return;
        }

        showError(null);
        setLoading(true);
        api().changePassword(new ChangePasswordRequest(current, next)).enqueue(cb(
                tokens -> {
                    session().setTokens(tokens.accessToken, tokens.refreshToken);
                    api().me().enqueue(cb(
                            user -> {
                                session().setUser(user);
                                toast("Пароль изменён");
                                if (forced) {
                                    Intent intent = new Intent(this, MainActivity.class);
                                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(intent);
                                }
                                finish();
                            },
                            (message, code) -> {
                                setLoading(false);
                                showError(message);
                            }));
                },
                (message, code) -> {
                    setLoading(false);
                    showError(message);
                }));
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
