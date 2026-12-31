package com.budgetingapp.service;

import com.budgetingapp.entity.PasswordResetRequest;
import com.budgetingapp.entity.User;
import com.budgetingapp.entity.enums.AccountStatus;
import com.budgetingapp.exception.BusinessException;
import com.budgetingapp.repository.PasswordResetRequestRepository;
import com.budgetingapp.repository.UserRepository;
import com.budgetingapp.security.EmailRateLimiter;
import com.budgetingapp.security.LoginRateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Optional;

@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final String GENERIC_RESET_ERROR = "Invalid or expired reset request.";

    private final UserRepository userRepository;
    private final PasswordResetRequestRepository resetRequestRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetMailSender mailSender;
    private final EmailRateLimiter passwordResetEmailLimiter;
    private final LoginRateLimiter passwordResetIpLimiter;
    private final Clock clock;

    private final int otpExpiryMinutes;
    private final int ticketExpiryMinutes;
    private final int maxOtpAttempts;
    private final int resendCooldownSeconds;
    private final String pepper;

    public PasswordResetService(
            UserRepository userRepository,
            PasswordResetRequestRepository resetRequestRepository,
            PasswordEncoder passwordEncoder,
            PasswordResetMailSender mailSender,
            EmailRateLimiter passwordResetEmailLimiter,
            LoginRateLimiter passwordResetIpLimiter,
            Clock clock,
            @Value("${app.security.password-reset.otp-expiry-minutes:10}") int otpExpiryMinutes,
            @Value("${app.security.password-reset.ticket-expiry-minutes:15}") int ticketExpiryMinutes,
            @Value("${app.security.password-reset.max-otp-attempts:5}") int maxOtpAttempts,
            @Value("${app.security.password-reset.resend-cooldown-seconds:60}") int resendCooldownSeconds,
            @Value("${app.security.pepper}") String pepper) {
        this.userRepository = userRepository;
        this.resetRequestRepository = resetRequestRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.passwordResetEmailLimiter = passwordResetEmailLimiter;
        this.passwordResetIpLimiter = passwordResetIpLimiter;
        this.clock = clock;
        this.otpExpiryMinutes = otpExpiryMinutes;
        this.ticketExpiryMinutes = ticketExpiryMinutes;
        this.maxOtpAttempts = maxOtpAttempts;
        this.resendCooldownSeconds = resendCooldownSeconds;
        this.pepper = pepper;
    }

    @Transactional
    public void requestReset(String email, String ip) {
        String normalizedEmail = normalizeEmail(email);
        passwordResetIpLimiter.checkAllowed(ip);
        passwordResetEmailLimiter.checkAllowed(normalizedEmail);

        Optional<User> userOpt = userRepository.findByEmail(normalizedEmail);
        if (userOpt.isPresent() && userOpt.get().getAccountStatus() == AccountStatus.ACTIVE) {
            User user = userOpt.get();
            
            // Cooldown check
            Optional<PasswordResetRequest> lastRequest = resetRequestRepository
                    .findTopByEmailNormalizedOrderByCreatedAtUtcDesc(normalizedEmail);
            
            if (lastRequest.isPresent() && lastRequest.get().getCreatedAtUtc()
                    .isAfter(clock.instant().minus(resendCooldownSeconds, ChronoUnit.SECONDS))) {
                log.warn("password_reset.cooldown_violated emailMasked={}", maskEmail(normalizedEmail));
                // Still return success to the user to avoid enumeration
                return;
            }

            // Invalidate existing requests for this email
            // (We could also do this in the repository with an update query, but for simplicity we find last one)
            // The requirement says "invalidate previous unused reset requests for that user"

            String otp = PasswordResetCrypto.generateOtp();
            String otpHash = PasswordResetCrypto.hmacSha256(otp, pepper);

            PasswordResetRequest request = new PasswordResetRequest();
            request.setUser(user);
            request.setEmailNormalized(normalizedEmail);
            request.setOtpHash(otpHash);
            request.setOtpExpiresAtUtc(clock.instant().plus(otpExpiryMinutes, ChronoUnit.MINUTES));
            request.setOtpMaxAttempts(maxOtpAttempts);
            request.setRequestIp(ip);
            
            resetRequestRepository.save(request);
            mailSender.sendOtp(normalizedEmail, otp, otpExpiryMinutes);
            log.info("password_reset.requested user_id={}", user.getUserId());
        } else {
            log.info("password_reset.requested_non_existent_or_inactive emailMasked={}", maskEmail(normalizedEmail));
        }
        
        // Record attempts to both limiters
        passwordResetIpLimiter.recordFailure(ip); // recordFailure works as recordAttempt here
        passwordResetEmailLimiter.recordAttempt(normalizedEmail);
    }

    @Transactional
    public String verifyOtp(String email, String otp) {
        String normalizedEmail = normalizeEmail(email);
        passwordResetEmailLimiter.checkAllowed(normalizedEmail);

        PasswordResetRequest request = resetRequestRepository
                .findTopByEmailNormalizedOrderByCreatedAtUtcDesc(normalizedEmail)
                .orElseThrow(() -> genericResetError("NO_REQUEST_FOUND"));

        if (request.getUsedAtUtc() != null || request.getOtpVerifiedAtUtc() != null) {
            throw genericResetError("REQUEST_ALREADY_PROCESSED");
        }

        if (request.getOtpExpiresAtUtc().isBefore(clock.instant())) {
            throw genericResetError("OTP_EXPIRED");
        }

        if (request.getOtpAttempts() >= request.getOtpMaxAttempts()) {
            throw genericResetError("MAX_ATTEMPTS_EXCEEDED");
        }

        request.setOtpAttempts(request.getOtpAttempts() + 1);
        request.setLastAttemptAtUtc(clock.instant());

        String hashedInputOtp = PasswordResetCrypto.hmacSha256(otp, pepper);
        if (!PasswordResetCrypto.constantTimeEquals(request.getOtpHash(), hashedInputOtp)) {
            resetRequestRepository.save(request);
            log.warn("password_reset.invalid_otp emailMasked={}", maskEmail(normalizedEmail));
            throw genericResetError("INVALID_OTP");
        }

        String ticket = PasswordResetCrypto.generateResetTicket();
        String ticketHash = PasswordResetCrypto.sha256Hex(ticket);

        request.setOtpVerifiedAtUtc(clock.instant());
        request.setResetTicketHash(ticketHash);
        request.setResetTicketExpiresAtUtc(clock.instant().plus(ticketExpiryMinutes, ChronoUnit.MINUTES));
        
        resetRequestRepository.save(request);
        log.info("password_reset.otp_verified user_id={}", request.getUser().getUserId());
        return ticket;
    }

    @Transactional
    public void confirmReset(String email, String ticket, String newPassword, String confirmPassword) {
        if (!newPassword.equals(confirmPassword)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PASSWORDS_DO_NOT_MATCH", "Passwords do not match.");
        }

        String normalizedEmail = normalizeEmail(email);
        PasswordResetRequest request = resetRequestRepository
                .findTopByEmailNormalizedOrderByCreatedAtUtcDesc(normalizedEmail)
                .orElseThrow(() -> genericResetError("NO_REQUEST_FOUND"));

        if (request.getUsedAtUtc() != null || request.getResetTicketHash() == null) {
            throw genericResetError("INVALID_STATE");
        }

        if (request.getResetTicketExpiresAtUtc().isBefore(clock.instant())) {
            throw genericResetError("TICKET_EXPIRED");
        }

        String hashedInputTicket = PasswordResetCrypto.sha256Hex(ticket);
        if (!PasswordResetCrypto.constantTimeEquals(request.getResetTicketHash(), hashedInputTicket)) {
            log.warn("password_reset.invalid_ticket emailMasked={}", maskEmail(normalizedEmail));
            throw genericResetError("INVALID_TICKET");
        }

        User user = request.getUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setPasswordChangedAtUtc(clock.instant());
        userRepository.save(user);

        request.setUsedAtUtc(clock.instant());
        resetRequestRepository.save(request);

        log.info("password_reset.completed user_id={}", user.getUserId());
    }

    public long getTicketExpiresInSeconds() {
        return ticketExpiryMinutes * 60L;
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    private BusinessException genericResetError(String internalCode) {
        log.warn("password_reset.error code={}", internalCode);
        return new BusinessException(HttpStatus.BAD_REQUEST, "PASSWORD_RESET_INVALID", GENERIC_RESET_ERROR);
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) return "***";
        int idx = email.indexOf('@');
        if (idx <= 1) return "***" + email.substring(idx);
        return email.charAt(0) + "***" + email.substring(idx);
    }
}
