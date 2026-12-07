package ru.mirea.datacenter.android.util;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class PasswordRules {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 64;
    private static final int MAX_BYTES = 72;

    private PasswordRules() {
    }

    public static List<String> validate(String password, String username) {
        List<String> problems = new ArrayList<>();
        if (password == null || password.length() < MIN_LENGTH) {
            problems.add("минимум " + MIN_LENGTH + " символов");
            return problems;
        }
        if (password.length() > MAX_LENGTH || password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            problems.add("слишком длинный пароль");
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        boolean hasSpace = false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isLetter(c)) {
                hasLetter = true;
            }
            if (Character.isDigit(c)) {
                hasDigit = true;
            }
            if (Character.isWhitespace(c)) {
                hasSpace = true;
            }
        }
        if (!hasLetter) {
            problems.add("нужна хотя бы одна буква");
        }
        if (!hasDigit) {
            problems.add("нужна хотя бы одна цифра");
        }
        if (hasSpace) {
            problems.add("пробелы недопустимы");
        }
        if (username != null && username.length() >= 3
                && password.toLowerCase(Locale.ROOT).contains(username.toLowerCase(Locale.ROOT))) {
            problems.add("пароль не должен содержать логин");
        }
        return problems;
    }

    public static boolean isValid(String password, String username) {
        return validate(password, username).isEmpty();
    }

    public static String describe(String password, String username) {
        List<String> problems = validate(password, username);
        if (problems.isEmpty()) {
            return null;
        }
        return "Пароль не подходит: " + String.join("; ", problems);
    }
}
