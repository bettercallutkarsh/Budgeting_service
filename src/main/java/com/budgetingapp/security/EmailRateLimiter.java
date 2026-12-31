package com.budgetingapp.security;

import com.budgetingapp.exception.BusinessException;
import org.springframework.http.HttpStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.concurrent.ConcurrentHashMap;

public class EmailRateLimiter {

    private final int maxAttempts;
    private final Duration window;
    private final Clock clock;
    private final ConcurrentHashMap<String, ArrayDeque<Instant>> attempts = new ConcurrentHashMap<>();

    public EmailRateLimiter(int maxAttempts, Duration window, Clock clock) {
        this.maxAttempts = maxAttempts;
        this.window = window;
        this.clock = clock;
    }

    public void checkAllowed(String email) {
        Instant now = clock.instant();
        Instant cutoff = now.minus(window);
        attempts.computeIfPresent(email, (key, timestamps) -> {
            prune(timestamps, cutoff);
            if (timestamps.size() >= maxAttempts) {
                throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED",
                        "Too many requests for this email. Please try again later.");
            }
            return timestamps.isEmpty() ? null : timestamps;
        });
    }

    public void recordAttempt(String email) {
        Instant now = clock.instant();
        attempts.compute(email, (key, timestamps) -> {
            ArrayDeque<Instant> entry = timestamps == null ? new ArrayDeque<>() : timestamps;
            prune(entry, now.minus(window));
            entry.addLast(now);
            return entry;
        });
    }

    private void prune(ArrayDeque<Instant> timestamps, Instant cutoff) {
        while (!timestamps.isEmpty() && !timestamps.peekFirst().isAfter(cutoff)) {
            timestamps.removeFirst();
        }
    }
}
