package com.budgetingapp.service;

import com.budgetingapp.entity.PasswordResetRequest;
import com.budgetingapp.entity.User;
import com.budgetingapp.entity.enums.AccountStatus;
import com.budgetingapp.repository.PasswordResetRequestRepository;
import com.budgetingapp.repository.UserRepository;
import com.budgetingapp.security.EmailRateLimiter;
import com.budgetingapp.security.LoginRateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    private PasswordResetService passwordResetService;
    @Mock private UserRepository userRepository;
    @Mock private PasswordResetRequestRepository resetRequestRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private PasswordResetMailSender mailSender;
    @Mock private EmailRateLimiter emailRateLimiter;
    @Mock private LoginRateLimiter ipRateLimiter;
    private final Clock clock = Clock.fixed(Instant.parse("2025-01-01T10:00:00Z"), ZoneId.of("UTC"));

    @BeforeEach
    void setUp() {
        passwordResetService = new PasswordResetService(userRepository, resetRequestRepository, 
                passwordEncoder, mailSender, emailRateLimiter, ipRateLimiter, clock, 
                10, 15, 5, 60, "pepper");
    }

    @Test
    void requestReset_CreatesOtpForActiveUser() {
        User user = new User();
        user.setUserId(1L);
        user.setEmail("test@example.com");
        user.setAccountStatus(AccountStatus.ACTIVE);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));

        passwordResetService.requestReset("test@example.com", "127.0.0.1");

        ArgumentCaptor<PasswordResetRequest> captor = ArgumentCaptor.forClass(PasswordResetRequest.class);
        verify(resetRequestRepository).save(captor.capture());
        assertNotNull(captor.getValue().getOtpHash());
        verify(mailSender).sendOtp(eq("test@example.com"), any(), eq(10));
    }

    @Test
    void verifyOtp_ReturnsTicketOnSuccess() {
        PasswordResetRequest request = new PasswordResetRequest();
        request.setOtpHash(PasswordResetCrypto.hmacSha256("123456", "pepper"));
        request.setOtpExpiresAtUtc(clock.instant().plus(10, ChronoUnit.MINUTES));
        request.setOtpMaxAttempts(5);
        request.setUser(new User());

        when(resetRequestRepository.findTopByEmailNormalizedOrderByCreatedAtUtcDesc("test@example.com"))
                .thenReturn(Optional.of(request));

        String ticket = passwordResetService.verifyOtp("test@example.com", "123456");

        assertNotNull(ticket);
        assertNotNull(request.getResetTicketHash());
        assertNotNull(request.getOtpVerifiedAtUtc());
    }

    @Test
    void confirmReset_UpdatesPasswordAndInvalidatesSessions() {
        User user = new User();
        user.setUserId(1L);
        PasswordResetRequest request = new PasswordResetRequest();
        request.setUser(user);
        request.setResetTicketHash(PasswordResetCrypto.sha256Hex("ticket-123"));
        request.setResetTicketExpiresAtUtc(clock.instant().plus(15, ChronoUnit.MINUTES));

        when(resetRequestRepository.findTopByEmailNormalizedOrderByCreatedAtUtcDesc("test@example.com"))
                .thenReturn(Optional.of(request));
        when(passwordEncoder.encode("NewPassword123!")).thenReturn("new-hash");

        passwordResetService.confirmReset("test@example.com", "ticket-123", "NewPassword123!", "NewPassword123!");

        assertEquals("new-hash", user.getPasswordHash());
        assertNotNull(user.getPasswordChangedAtUtc());
        assertNotNull(request.getUsedAtUtc());
    }
}
