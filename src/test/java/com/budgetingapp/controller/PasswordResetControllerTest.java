package com.budgetingapp.controller;

import com.budgetingapp.config.SecurityConfig;
import com.budgetingapp.config.TimeConfig;
import com.budgetingapp.exception.GlobalExceptionHandler;
import com.budgetingapp.repository.UserRepository;
import com.budgetingapp.security.PasswordResetSecurityConfig;
import com.budgetingapp.service.AuthService;
import com.budgetingapp.service.PasswordResetService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {PasswordResetController.class, AuthController.class})
@Import({SecurityConfig.class, PasswordResetSecurityConfig.class, AuthService.class, GlobalExceptionHandler.class, TimeConfig.class})
class PasswordResetControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PasswordResetService passwordResetService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void requestReset_WithoutCsrf_Returns403() throws Exception {
        mockMvc.perform(post("/api/v1/auth/password-reset/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@example.com\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void requestReset_WithCsrf_Succeeds() throws Exception {
        var cookie = fetchCsrf();

        mockMvc.perform(post("/api/v1/auth/password-reset/request")
                        .cookie(cookie)
                        .header("X-XSRF-TOKEN", cookie.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("If an account exists for this email, a password reset code has been sent."));

        verify(passwordResetService).requestReset(any(), any());
    }

    @Test
    void verifyOtp_ValidOtp_ReturnsTicket() throws Exception {
        var cookie = fetchCsrf();
        when(passwordResetService.verifyOtp("test@example.com", "123456")).thenReturn("ticket-abc");
        when(passwordResetService.getTicketExpiresInSeconds()).thenReturn(900L);

        mockMvc.perform(post("/api/v1/auth/password-reset/verify-otp")
                        .cookie(cookie)
                        .header("X-XSRF-TOKEN", cookie.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@example.com\", \"otp\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resetTicket").value("ticket-abc"))
                .andExpect(jsonPath("$.expiresInSeconds").value(900));
    }

    private jakarta.servlet.http.Cookie fetchCsrf() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/auth/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        var cookie = result.getResponse().getCookie("XSRF-TOKEN");
        assertNotNull(cookie);
        return cookie;
    }
}
