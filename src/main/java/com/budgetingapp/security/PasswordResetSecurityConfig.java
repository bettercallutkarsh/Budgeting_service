package com.budgetingapp.security;

import com.budgetingapp.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;

@Configuration
public class PasswordResetSecurityConfig {

    @Bean
    public EmailRateLimiter passwordResetEmailLimiter(
            @Value("${app.security.password-reset.rate-limit.max-requests:5}") int maxRequests,
            @Value("${app.security.password-reset.rate-limit.window-minutes:15}") long windowMinutes,
            Clock clock) {
        return new EmailRateLimiter(maxRequests, Duration.ofMinutes(windowMinutes), clock);
    }

    @Bean
    public PasswordChangedSessionInvalidationFilter passwordChangedSessionInvalidationFilter(
            UserRepository userRepository, SecurityErrorWriter securityErrorWriter) {
        return new PasswordChangedSessionInvalidationFilter(userRepository, securityErrorWriter);
    }
}
