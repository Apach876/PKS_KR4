package ru.mirea.datacenter.android.model;

import java.util.ArrayList;
import java.util.List;

public final class StatsDto {

    private StatsDto() {
    }

    public static class KeyCount {
        public String key;
        public long count;
    }

    public static class Summary {
        public long total;
        public long active;
        public long archived;
        public long backupEnabledCount;
        public double avgCoreCount;
        public List<KeyCount> byDataCenter = new ArrayList<>();
        public List<KeyCount> byStatus = new ArrayList<>();
        public List<KeyCount> byRisk = new ArrayList<>();
    }
}
