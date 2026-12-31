package com.budgetingapp.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

@Entity
@Table(name = "password_reset_requests")
public class PasswordResetRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "reset_request_id", nullable = false, columnDefinition = "BIGINT UNSIGNED")
    private Long resetRequestId;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @NotNull
    @Size(max = 254)
    @Column(name = "email_normalized", nullable = false, length = 254)
    private String emailNormalized;

    @NotNull
    @Size(max = 255)
    @Column(name = "otp_hash", nullable = false, length = 255)
    private String otpHash;

    @NotNull
    @Column(name = "otp_expires_at_utc", nullable = false)
    private Instant otpExpiresAtUtc;

    @NotNull
    @Column(name = "otp_attempts", nullable = false)
    private Integer otpAttempts = 0;

    @NotNull
    @Column(name = "otp_max_attempts", nullable = false)
    private Integer otpMaxAttempts = 5;

    @Column(name = "otp_verified_at_utc")
    private Instant otpVerifiedAtUtc;

    @Size(max = 255)
    @Column(name = "reset_ticket_hash", length = 255)
    private String resetTicketHash;

    @Column(name = "reset_ticket_expires_at_utc")
    private Instant resetTicketExpiresAtUtc;

    @Column(name = "used_at_utc")
    private Instant usedAtUtc;

    @Size(max = 64)
    @Column(name = "request_ip", length = 64)
    private String requestIp;

    @Column(name = "last_attempt_at_utc")
    private Instant lastAttemptAtUtc;

    @Column(name = "created_at_utc", nullable = false, insertable = false, updatable = false)
    private Instant createdAtUtc;

    @Column(name = "updated_at_utc", nullable = false, insertable = false, updatable = false)
    private Instant updatedAtUtc;

    public PasswordResetRequest() {}

    public Long getResetRequestId() { return resetRequestId; }
    public void setResetRequestId(Long resetRequestId) { this.resetRequestId = resetRequestId; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getEmailNormalized() { return emailNormalized; }
    public void setEmailNormalized(String emailNormalized) { this.emailNormalized = emailNormalized; }
    public String getOtpHash() { return otpHash; }
    public void setOtpHash(String otpHash) { this.otpHash = otpHash; }
    public Instant getOtpExpiresAtUtc() { return otpExpiresAtUtc; }
    public void setOtpExpiresAtUtc(Instant otpExpiresAtUtc) { this.otpExpiresAtUtc = otpExpiresAtUtc; }
    public Integer getOtpAttempts() { return otpAttempts; }
    public void setOtpAttempts(Integer otpAttempts) { this.otpAttempts = otpAttempts; }
    public Integer getOtpMaxAttempts() { return otpMaxAttempts; }
    public void setOtpMaxAttempts(Integer otpMaxAttempts) { this.otpMaxAttempts = otpMaxAttempts; }
    public Instant getOtpVerifiedAtUtc() { return otpVerifiedAtUtc; }
    public void setOtpVerifiedAtUtc(Instant otpVerifiedAtUtc) { this.otpVerifiedAtUtc = otpVerifiedAtUtc; }
    public String getResetTicketHash() { return resetTicketHash; }
    public void setResetTicketHash(String resetTicketHash) { this.resetTicketHash = resetTicketHash; }
    public Instant getResetTicketExpiresAtUtc() { return resetTicketExpiresAtUtc; }
    public void setResetTicketExpiresAtUtc(Instant resetTicketExpiresAtUtc) { this.resetTicketExpiresAtUtc = resetTicketExpiresAtUtc; }
    public Instant getUsedAtUtc() { return usedAtUtc; }
    public void setUsedAtUtc(Instant usedAtUtc) { this.usedAtUtc = usedAtUtc; }
    public String getRequestIp() { return requestIp; }
    public void setRequestIp(String requestIp) { this.requestIp = requestIp; }
    public Instant getLastAttemptAtUtc() { return lastAttemptAtUtc; }
    public void setLastAttemptAtUtc(Instant lastAttemptAtUtc) { this.lastAttemptAtUtc = lastAttemptAtUtc; }
    public Instant getCreatedAtUtc() { return createdAtUtc; }
    public Instant getUpdatedAtUtc() { return updatedAtUtc; }
}
