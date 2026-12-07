package ru.mirea.datacenter.android.util;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class Formatters {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final Pattern TAG_PATTERN = Pattern.compile("^[\\p{L}\\p{N}_.:\\- ]{1,40}$");
    private static final Pattern EXTERNAL_ID = Pattern.compile("^[A-Za-z0-9._-]{1,64}$");

    private Formatters() {
    }

    public static String status(String value) {
        if ("RUNNING".equals(value)) {
            return "Работает";
        }
        if ("STOPPED".equals(value)) {
            return "Остановлен";
        }
        return value == null ? "—" : value;
    }

    public static String risk(String value) {
        if ("LOW".equals(value)) {
            return "Низкий риск";
        }
        if ("MEDIUM".equals(value)) {
            return "Средний риск";
        }
        if ("HIGH".equals(value)) {
            return "Высокий риск";
        }
        return value == null ? "—" : value;
    }

    public static String role(String value) {
        if ("USER".equals(value)) {
            return "Просмотр";
        }
        if ("SUPPORT".equals(value)) {
            return "Редактирование";
        }
        if ("ADMIN".equals(value)) {
            return "Администратор";
        }
        return value == null ? "—" : value;
    }

    public static String yesNo(boolean value) {
        return value ? "Да" : "Нет";
    }

    public static String date(String iso) {
        return date(iso, ZoneId.systemDefault());
    }

    public static String date(String iso, ZoneId zone) {
        if (iso == null || iso.isEmpty()) {
            return "—";
        }
        try {
            return DATE_FORMAT.format(Instant.parse(iso).atZone(zone));
        } catch (Exception e) {
            return iso;
        }
    }

    public static List<String> parseTags(String input) {
        Set<String> result = new LinkedHashSet<>();
        if (input != null) {
            for (String part : input.split("[,;]")) {
                String tag = part.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
                if (!tag.isEmpty()) {
                    result.add(tag);
                }
            }
        }
        return new ArrayList<>(result);
    }

    public static String joinTags(List<String> tags) {
        return tags == null ? "" : String.join(", ", tags);
    }

    public static boolean isValidTag(String tag) {
        return tag != null && TAG_PATTERN.matcher(tag).matches();
    }

    public static boolean isValidExternalId(String value) {
        return value != null && EXTERNAL_ID.matcher(value).matches();
    }
}
