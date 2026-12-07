package ru.mirea.datacenter.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import ru.mirea.datacenter.android.DataCenterApp;
import ru.mirea.datacenter.android.net.ApiCallback;
import ru.mirea.datacenter.android.net.DataCenterApi;
import ru.mirea.datacenter.android.security.SessionManager;

public abstract class BaseActivity extends AppCompatActivity implements SessionManager.Listener {

    protected interface Ok<T> {
        void run(T body);
    }

    protected interface Err {
        void run(String message, int code);
    }

    protected boolean requiresSession() {
        return true;
    }

    protected SessionManager session() {
        return ((DataCenterApp) getApplication()).getSession();
    }

    protected DataCenterApi api() {
        return ((DataCenterApp) getApplication()).getApi();
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (requiresSession()) {
            if (!session().isLoggedIn()) {
                goToLogin(false);
                return;
            }
            session().addListener(this);
        }
    }

    @Override
    protected void onDestroy() {
        session().removeListener(this);
        super.onDestroy();
    }

    @Override
    public void onSessionLost() {
        if (!isFinishing()) {
            goToLogin(true);
        }
    }

    protected void goToLogin(boolean expired) {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        if (expired) {
            intent.putExtra(LoginActivity.EXTRA_EXPIRED, true);
        }
        startActivity(intent);
        finish();
    }

    protected boolean alive() {
        return !isFinishing() && !isDestroyed();
    }

    protected void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    protected void enableBack() {
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    protected <T> ApiCallback<T> cb(final Ok<T> ok) {
        return cb(ok, null);
    }

    protected <T> ApiCallback<T> cb(final Ok<T> ok, final Err err) {
        return new ApiCallback<T>() {
            @Override
            public void onSuccess(T body) {
                if (alive()) {
                    ok.run(body);
                }
            }

            @Override
            public void onError(String message, int code) {
                if (!alive()) {
                    return;
                }
                if (err != null) {
                    err.run(message, code);
                } else {
                    toast(message);
                }
            }
        };
    }
}
