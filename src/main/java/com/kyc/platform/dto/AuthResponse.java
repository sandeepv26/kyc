package com.kyc.platform.dto;

import com.kyc.platform.model.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
    private String token;
    private String id; // User ID
    private String username;
    private String email;
    private Role role;
    private String profileId; // customerId or issuerId (if applicable)
}
