package com.budgetingapp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class SmtpPasswordResetMailSender implements PasswordResetMailSender {

    private static final Logger log = LoggerFactory.getLogger(SmtpPasswordResetMailSender.class);

    private final JavaMailSender mailSender;
    private final String fromEmail;

    public SmtpPasswordResetMailSender(JavaMailSender mailSender,
                                       @Value("${app.mail.from:noreply@budgetingapp.com}") String fromEmail) {
        this.mailSender = mailSender;
        this.fromEmail = fromEmail;
    }

    @Override
    public void sendOtp(String toEmail, String otpCode, int expiryMinutes) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject("Password Reset Verification Code");
            message.setText("Hello,\n\n" +
                    "You have requested to reset your password for Budgeting App.\n" +
                    "Your one-time password (OTP) is: " + otpCode + "\n" +
                    "This code will expire in " + expiryMinutes + " minutes.\n\n" +
                    "If you did not request this password reset, please ignore this email.\n\n" +
                    "Best regards,\nBudgeting App Team");
            mailSender.send(message);
            log.info("password_reset.email_sent emailMasked={}", maskEmail(toEmail));
        } catch (Exception ex) {
            log.error("password_reset.email_failed emailMasked={} error={}", maskEmail(toEmail), ex.getMessage());
        }
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) {
            return "***";
        }
        int idx = email.indexOf('@');
        if (idx <= 1) {
            return "***" + email.substring(idx);
        }
        return email.charAt(0) + "***" + email.substring(idx);
    }
}
