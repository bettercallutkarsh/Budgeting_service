package com.budgetingapp.service;

public interface PasswordResetMailSender {
    void sendOtp(String toEmail, String otpCode, int expiryMinutes);
}
