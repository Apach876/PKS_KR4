package ru.mirea.datacenter.android.security;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import ru.mirea.datacenter.android.model.AdminDto.UserView;

public class SessionManager {

    public interface Listener {
        void onSessionLost();
    }

    private final SecureTokenStore store;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();

    private volatile String accessToken;
    private volatile UserView user;

    public SessionManager(Context context) {
        this.store = new SecureTokenStore(context);
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getRefreshToken() {
        return store.load();
    }

    public boolean hasRefreshToken() {
        return store.has();
    }

    public void setTokens(String access, String refresh) {
        this.accessToken = access;
        if (refresh != null) {
            store.save(refresh);
        }
    }

    public UserView getUser() {
        return user;
    }

    public void setUser(UserView user) {
        this.user = user;
    }

    public boolean isLoggedIn() {
        return user != null && accessToken != null;
    }

    public boolean canEdit() {
        UserView u = user;
        return u != null && ("SUPPORT".equals(u.role) || "ADMIN".equals(u.role));
    }

    public boolean isAdmin() {
        UserView u = user;
        return u != null && "ADMIN".equals(u.role);
    }

    public void clear() {
        accessToken = null;
        user = null;
        store.clear();
    }

    public void expire() {
        clear();
        mainHandler.post(() -> {
            for (Listener listener : listeners) {
                listener.onSessionLost();
            }
        });
    }

    public void addListener(Listener listener) {
        listeners.add(listener);
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }
}
