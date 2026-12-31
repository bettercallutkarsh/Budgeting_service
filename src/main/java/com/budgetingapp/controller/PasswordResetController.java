package com.budgetingapp.controller;

import com.budgetingapp.dto.request.PasswordResetConfirmDto;
import com.budgetingapp.dto.request.PasswordResetRequestDto;
import com.budgetingapp.dto.request.PasswordResetVerifyDto;
import com.budgetingapp.dto.response.MessageResponse;
import com.budgetingapp.dto.response.PasswordResetVerifyResponse;
import com.budgetingapp.security.ClientIpResolver;
import com.budgetingapp.service.PasswordResetService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth/password-reset")
public class PasswordResetController {

    private final PasswordResetService passwordResetService;
    private final ClientIpResolver clientIpResolver;

    public PasswordResetController(PasswordResetService passwordResetService, ClientIpResolver clientIpResolver) {
        this.passwordResetService = passwordResetService;
        this.clientIpResolver = clientIpResolver;
    }

    @PostMapping("/request")
    public ResponseEntity<MessageResponse> requestReset(@Valid @RequestBody PasswordResetRequestDto request, HttpServletRequest httpRequest) {
        passwordResetService.requestReset(request.getEmail(), clientIpResolver.resolve(httpRequest));
        return ResponseEntity.ok(new MessageResponse("If an account exists for this email, a password reset code has been sent."));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<PasswordResetVerifyResponse> verifyOtp(@Valid @RequestBody PasswordResetVerifyDto request) {
        String ticket = passwordResetService.verifyOtp(request.getEmail(), request.getOtp());
        return ResponseEntity.ok(new PasswordResetVerifyResponse(ticket, passwordResetService.getTicketExpiresInSeconds()));
    }

    @PostMapping("/confirm")
    public ResponseEntity<MessageResponse> confirmReset(@Valid @RequestBody PasswordResetConfirmDto request) {
        passwordResetService.confirmReset(request.getEmail(), request.getResetTicket(), request.getNewPassword(), request.getConfirmPassword());
        return ResponseEntity.ok(new MessageResponse("Password has been reset successfully. Please sign in."));
    }
}
