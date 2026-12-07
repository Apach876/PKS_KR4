package ru.mirea.datacenter.android.net;

import java.io.IOException;
import java.util.UUID;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import ru.mirea.datacenter.android.security.SessionManager;

public class AuthInterceptor implements Interceptor {

    private final SessionManager session;

    public AuthInterceptor(SessionManager session) {
        this.session = session;
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request original = chain.request();
        Request.Builder builder = original.newBuilder()
                .header("X-Correlation-Id", UUID.randomUUID().toString());
        String path = original.url().encodedPath();
        String token = session.getAccessToken();
        boolean authEndpoint = path.endsWith("/auth/login") || path.endsWith("/auth/refresh");
        if (token != null && !authEndpoint) {
            builder.header("Authorization", "Bearer " + token);
        }
        return chain.proceed(builder.build());
    }
}
