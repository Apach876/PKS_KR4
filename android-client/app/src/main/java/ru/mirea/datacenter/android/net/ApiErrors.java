package ru.mirea.datacenter.android.net;

import com.google.gson.Gson;

import java.io.IOException;

import retrofit2.Response;
import ru.mirea.datacenter.android.model.ApiError;

public final class ApiErrors {

    private static final Gson GSON = new Gson();

    private ApiErrors() {
    }

    public static String message(Response<?> response) {
        String fromServer = null;
        try {
            if (response.errorBody() != null) {
                ApiError error = GSON.fromJson(response.errorBody().charStream(), ApiError.class);
                if (error != null) {
                    StringBuilder sb = new StringBuilder();
                    if (error.message != null) {
                        sb.append(error.message);
                    }
                    if (error.errors != null) {
                        for (ApiError.FieldProblem p : error.errors) {
                            sb.append("\n").append(p.field).append(": ").append(p.message);
                        }
                    }
                    if (sb.length() > 0) {
                        fromServer = sb.toString();
                    }
                }
            }
        } catch (Exception ignored) {
            fromServer = null;
        }
        if (fromServer != null) {
            return fromServer;
        }
        switch (response.code()) {
            case 401:
                return "Требуется вход";
            case 403:
                return "Недостаточно прав";
            case 404:
                return "Не найдено";
            case 409:
                return "Запись уже изменили. Обновите данные";
            case 429:
                return "Слишком много попыток. Повторите позже";
            default:
                return "Ошибка сервера (" + response.code() + ")";
        }
    }

    public static String network(Throwable t) {
        if (t instanceof IOException) {
            return "Нет связи с сервером";
        }
        return "Ошибка запроса";
    }
}
