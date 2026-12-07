package ru.mirea.datacenter.android.net;

import com.google.gson.Gson;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.Authenticator;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.Route;
import ru.mirea.datacenter.android.model.AuthDto.RefreshRequest;
import ru.mirea.datacenter.android.model.AuthDto.TokenResponse;
import ru.mirea.datacenter.android.security.SessionManager;

public class TokenAuthenticator implements Authenticator {

    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

    private final SessionManager session;
    private final String baseUrl;
    private final Gson gson = new Gson();
    private final OkHttpClient plainClient = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build();
    private final Object lock = new Object();

    public TokenAuthenticator(SessionManager session, String baseUrl) {
        this.session = session;
        this.baseUrl = baseUrl;
    }

    @Override
    public Request authenticate(Route route, Response response) throws IOException {
        String path = response.request().url().encodedPath();
        if (path.endsWith("/auth/login") || path.endsWith("/auth/refresh")) {
            return null;
        }
        if (responseCount(response) >= 2) {
            return null;
        }
        synchronized (lock) {
            String sent = bearerOf(response.request());
            String current = session.getAccessToken();
            if (current != null && !current.equals(sent)) {
                return withToken(response.request(), current);
            }
            String refresh = session.getRefreshToken();
            if (refresh == null) {
                session.expire();
                return null;
            }
            TokenResponse tokens = refresh(refresh);
            if (tokens == null || tokens.accessToken == null) {
                session.expire();
                return null;
            }
            session.setTokens(tokens.accessToken, tokens.refreshToken);
            return withToken(response.request(), tokens.accessToken);
        }
    }

    private TokenResponse refresh(String refreshToken) throws IOException {
        String body = gson.toJson(new RefreshRequest(refreshToken));
        Request request = new Request.Builder()
                .url(baseUrl + "auth/refresh")
                .post(RequestBody.create(body, JSON))
                .build();
        try (Response response = plainClient.newCall(request).execute()) {
            if (response.code() == 401 || response.code() == 403 || response.code() == 400) {
                return null;
            }
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException("Refresh failed: " + response.code());
            }
            return gson.fromJson(response.body().charStream(), TokenResponse.class);
        }
    }

    private static Request withToken(Request request, String token) {
        return request.newBuilder().header("Authorization", "Bearer " + token).build();
    }

    private static String bearerOf(Request request) {
        String header = request.header("Authorization");
        return header != null && header.startsWith("Bearer ") ? header.substring(7) : null;
    }

    private static int responseCount(Response response) {
        int count = 1;
        Response prior = response.priorResponse();
        while (prior != null) {
            count++;
            prior = prior.priorResponse();
        }
        return count;
    }
}
