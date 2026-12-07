package ru.mirea.datacenter.android.model;

public final class AdminDto {

    private AdminDto() {
    }

    public static class UserView {
        public String id;
        public String name;
        public String username;
        public String role;
        public boolean active;
        public boolean mustChangePassword;
        public String temporaryPassword;
    }

    public static class UserRequest {
        public String name;
        public String username;
        public String role;
        public boolean active;
    }

    public static class TempPasswordResponse {
        public String temporaryPassword;
    }

    public static class AuditView {
        public String id;
        public String username;
        public String eventType;
        public String entityType;
        public String entityId;
        public String description;
        public String correlationId;
        public String createdAt;
    }
}
