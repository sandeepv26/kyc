package com.kyc.platform.dto;

import com.kyc.platform.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequest {
    @NotBlank(message = "Username is required")
    private String username;

    @NotBlank(message = "Password is required")
    private String password;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @NotNull(message = "Role is required")
    private Role role;

    // Customer Specific Info
    private String fullName;
    private String phone;
    private String passportNumber;
    private String address;

    // Issuer Specific Info
    private String institutionName;
    private String institutionType; // GOVERNMENT, BANK, UTILITY, EMPLOYER
}
