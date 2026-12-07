package ru.mirea.datacenter.android;

import android.app.Application;

import ru.mirea.datacenter.android.net.ApiClient;
import ru.mirea.datacenter.android.net.DataCenterApi;
import ru.mirea.datacenter.android.security.SessionManager;

public class DataCenterApp extends Application {

    private SessionManager session;
    private ApiClient apiClient;

    @Override
    public void onCreate() {
        super.onCreate();
        session = new SessionManager(this);
        apiClient = new ApiClient(session);
    }

    public SessionManager getSession() {
        return session;
    }

    public DataCenterApi getApi() {
        return apiClient.api();
    }
}
