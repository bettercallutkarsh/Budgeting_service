package com.budgetingapp.dto.response;

public class PasswordResetVerifyResponse {
    private String resetTicket;
    private long expiresInSeconds;

    public PasswordResetVerifyResponse() {}

    public PasswordResetVerifyResponse(String resetTicket, long expiresInSeconds) {
        this.resetTicket = resetTicket;
        this.expiresInSeconds = expiresInSeconds;
    }

    public String getResetTicket() { return resetTicket; }
    public void setResetTicket(String resetTicket) { this.resetTicket = resetTicket; }
    public long getExpiresInSeconds() { return expiresInSeconds; }
    public void setExpiresInSeconds(long expiresInSeconds) { this.expiresInSeconds = expiresInSeconds; }
}
