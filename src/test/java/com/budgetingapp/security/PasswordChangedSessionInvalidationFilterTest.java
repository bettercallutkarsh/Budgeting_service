package com.budgetingapp.security;

import com.budgetingapp.entity.User;
import com.budgetingapp.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.util.Optional;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordChangedSessionInvalidationFilterTest {

    private PasswordChangedSessionInvalidationFilter filter;
    @Mock private UserRepository userRepository;
    @Mock private SecurityErrorWriter errorWriter;
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;
    @Mock private FilterChain filterChain;
    @Mock private HttpSession session;
    @Mock private SecurityContext securityContext;
    @Mock private Authentication authentication;

    @BeforeEach
    void setUp() {
        filter = new PasswordChangedSessionInvalidationFilter(userRepository, errorWriter);
        SecurityContextHolder.setContext(securityContext);
    }

    @Test
    void filter_InvalidatesSession_IfPasswordChangedAfterSessionCreation() throws Exception {
        UserPrincipal principal = new UserPrincipal(1L, "test@example.com", "hash", true);
        User user = new User();
        user.setPasswordChangedAtUtc(Instant.now());

        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(principal);
        when(userRepository.findByUserId(1L)).thenReturn(Optional.of(user));
        when(request.getSession(false)).thenReturn(session);
        // Session created 1 hour before password change
        when(session.getCreationTime()).thenReturn(user.getPasswordChangedAtUtc().minusSeconds(3600).toEpochMilli());

        filter.doFilterInternal(request, response, filterChain);

        verify(session).invalidate();
        verify(errorWriter).writeError(any(), any(), any(), any());
        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    void filter_AllowsSession_IfPasswordNotChanged() throws Exception {
        UserPrincipal principal = new UserPrincipal(1L, "test@example.com", "hash", true);
        User user = new User();

        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(principal);
        when(userRepository.findByUserId(1L)).thenReturn(Optional.of(user));

        filter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verify(session, never()).invalidate();
    }
}
