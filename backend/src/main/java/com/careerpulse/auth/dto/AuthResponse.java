package com.careerpulse.auth.dto;

public class AuthResponse {
    private String accessToken;
    private String refreshToken;
    private String tokenType = "Bearer";
    private long expiresInMs;
    private UserSummary user;
    private String verificationNotice;

    public AuthResponse() {}

    public AuthResponse(String accessToken, String refreshToken, long expiresInMs, UserSummary user, String verificationNotice) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiresInMs = expiresInMs;
        this.user = user;
        this.verificationNotice = verificationNotice;
    }

    public String getAccessToken() { return accessToken; }
    public void setAccessToken(String accessToken) { this.accessToken = accessToken; }
    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }
    public String getTokenType() { return tokenType; }
    public void setTokenType(String tokenType) { this.tokenType = tokenType; }
    public long getExpiresInMs() { return expiresInMs; }
    public void setExpiresInMs(long expiresInMs) { this.expiresInMs = expiresInMs; }
    public UserSummary getUser() { return user; }
    public void setUser(UserSummary user) { this.user = user; }
    public String getVerificationNotice() { return verificationNotice; }
    public void setVerificationNotice(String verificationNotice) { this.verificationNotice = verificationNotice; }

    public static class UserSummary {
        private Long id;
        private String email;
        private String fullName;
        private String role;
        private boolean emailVerified;

        public UserSummary() {}

        public UserSummary(Long id, String email, String fullName, String role, boolean emailVerified) {
            this.id = id;
            this.email = email;
            this.fullName = fullName;
            this.role = role;
            this.emailVerified = emailVerified;
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
        public boolean isEmailVerified() { return emailVerified; }
        public void setEmailVerified(boolean emailVerified) { this.emailVerified = emailVerified; }
    }
}
