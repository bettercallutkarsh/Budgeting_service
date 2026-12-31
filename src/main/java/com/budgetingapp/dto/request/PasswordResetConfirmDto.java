package com.budgetingapp.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Locale;

public class PasswordResetConfirmDto {
    @NotBlank(message = "email is required")
    @Email
    @Size(max = 254)
    private String email;

    @NotBlank(message = "resetTicket is required")
    private String resetTicket;

    @NotBlank(message = "newPassword is required")
    @Size(min = 12, max = 128, message = "newPassword must be between 12 and 128 characters")
    private String newPassword;

    @NotBlank(message = "confirmPassword is required")
    private String confirmPassword;

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email == null ? null : email.trim().toLowerCase(Locale.ROOT); }
    public String getResetTicket() { return resetTicket; }
    public void setResetTicket(String resetTicket) { this.resetTicket = resetTicket; }
    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}
