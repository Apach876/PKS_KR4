package ru.mirea.datacenter.android.model;

public final class AuthDto {

    private AuthDto() {
    }

    public static class LoginRequest {
        public String username;
        public String password;
        public String clientType = "NATIVE";

        public LoginRequest(String username, String password) {
            this.username = username;
            this.password = password;
        }
    }

    public static class RefreshRequest {
        public String refreshToken;

        public RefreshRequest(String refreshToken) {
            this.refreshToken = refreshToken;
        }
    }

    public static class ChangePasswordRequest {
        public String currentPassword;
        public String newPassword;

        public ChangePasswordRequest(String currentPassword, String newPassword) {
            this.currentPassword = currentPassword;
            this.newPassword = newPassword;
        }
    }

    public static class TokenResponse {
        public String accessToken;
        public String refreshToken;
        public boolean mustChangePassword;
    }
}
