package ru.mirea.datacenter.android.model;

public final class RefDto {

    private RefDto() {
    }

    public static class DataCenterView {
        public String id;
        public String name;
        public String location;
        public boolean active;
    }

    public static class DataCenterRequest {
        public String name;
        public String location;
        public boolean active;
    }
}
