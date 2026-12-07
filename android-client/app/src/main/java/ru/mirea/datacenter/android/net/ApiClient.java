package ru.mirea.datacenter.android.net;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import ru.mirea.datacenter.android.BuildConfig;
import ru.mirea.datacenter.android.security.SessionManager;

public class ApiClient {

    private final DataCenterApi api;

    public ApiClient(SessionManager session) {
        String baseUrl = BuildConfig.API_BASE_URL;
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .addInterceptor(new AuthInterceptor(session))
                .authenticator(new TokenAuthenticator(session, baseUrl))
                .build();
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        this.api = retrofit.create(DataCenterApi.class);
    }

    public DataCenterApi api() {
        return api;
    }
}
