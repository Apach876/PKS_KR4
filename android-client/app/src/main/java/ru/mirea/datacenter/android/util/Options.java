package ru.mirea.datacenter.android.util;

public final class Options {

    public static final String[] OS = {"DEBIAN", "UBUNTU", "WINDOWS"};
    public static final String[] STATUS = {"RUNNING", "STOPPED"};
    public static final String[] RISK = {"LOW", "MEDIUM", "HIGH"};
    public static final String[] ROLE = {"USER", "SUPPORT", "ADMIN"};

    private Options() {
    }

    public static String[] withAny(String[] values) {
        String[] result = new String[values.length + 1];
        result[0] = "";
        System.arraycopy(values, 0, result, 1, values.length);
        return result;
    }

    public static String[] statusLabels(String[] values) {
        String[] labels = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            labels[i] = values[i].isEmpty() ? "Любой" : Formatters.status(values[i]);
        }
        return labels;
    }

    public static String[] riskLabels(String[] values) {
        String[] labels = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            labels[i] = values[i].isEmpty() ? "Любой" : Formatters.risk(values[i]);
        }
        return labels;
    }

    public static String[] roleLabels(String[] values) {
        String[] labels = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            labels[i] = Formatters.role(values[i]);
        }
        return labels;
    }

    public static String[] plainLabels(String[] values) {
        String[] labels = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            labels[i] = values[i].isEmpty() ? "Любая" : values[i];
        }
        return labels;
    }

    public static int indexOf(String[] values, String value) {
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(value)) {
                return i;
            }
        }
        return 0;
    }
}
