package com.kyc.platform.service;

import com.kyc.platform.dto.AuthResponse;
import com.kyc.platform.dto.LoginRequest;
import com.kyc.platform.dto.RegisterRequest;
import com.kyc.platform.model.*;
import com.kyc.platform.repository.CustomerRepository;
import com.kyc.platform.repository.IssuerRepository;
import com.kyc.platform.repository.UserRepository;
import com.kyc.platform.security.JwtTokenProvider;
import com.kyc.platform.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final IssuerRepository issuerRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    @Transactional
    public AuthResponse registerUser(RegisterRequest request, String ipAddress) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username is already taken");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email is already in use");
        }

        // Create User
        User user = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .email(request.getEmail())
                .role(request.getRole())
                .createdAt(LocalDateTime.now())
                .build();

        userRepository.save(user);
        String profileId = null;

        // Create profile depending on role
        if (request.getRole() == Role.ROLE_CUSTOMER) {
            Customer customer = Customer.builder()
                    .userId(user.getId())
                    .fullName(request.getFullName() != null ? request.getFullName() : request.getUsername())
                    .email(request.getEmail())
                    .phone(request.getPhone())
                    .passportNumber(request.getPassportNumber())
                    .address(request.getAddress())
                    .kycStatus(KycStatus.NOT_STARTED)
                    .createdAt(LocalDateTime.now())
                    .build();
            customerRepository.save(customer);
            profileId = customer.getId();
            
            notificationService.sendInApp(user.getId(), "Welcome to Reusable KYC", 
                    "Welcome " + customer.getFullName() + "! Please upload your documents under 'KYC Onboarding' to get verified.");
        } else if (request.getRole() == Role.ROLE_ISSUER) {
            Issuer issuer = Issuer.builder()
                    .userId(user.getId())
                    .name(request.getInstitutionName() != null ? request.getInstitutionName() : request.getUsername())
                    .institutionType(request.getInstitutionType() != null ? request.getInstitutionType() : "GOVERNMENT")
                    .isApproved(true) // Auto-approved for this prototype/hackathon
                    .createdAt(LocalDateTime.now())
                    .build();
            issuerRepository.save(issuer);
            profileId = issuer.getId();
            
            notificationService.sendInApp(user.getId(), "Issuer Setup Complete", 
                    "Your organization has been configured. You can now verify customer documents and issue Verifiable Credentials.");
        }

        // Generate Token by authenticating
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
        String token = tokenProvider.generateToken(authentication);

        auditLogService.log(user.getId(), user.getUsername(), "USER_REGISTER", 
                "Registered new user with role: " + user.getRole(), ipAddress);

        return AuthResponse.builder()
                .token(token)
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .role(user.getRole())
                .profileId(profileId)
                .build();
    }

    public AuthResponse loginUser(LoginRequest request, String ipAddress) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String token = tokenProvider.generateToken(authentication);
        
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        
        String profileId = null;
        if (principal.getRole() == Role.ROLE_CUSTOMER) {
            profileId = customerRepository.findByUserId(principal.getId())
                    .map(Customer::getId)
                    .orElse(null);
        } else if (principal.getRole() == Role.ROLE_ISSUER) {
            profileId = issuerRepository.findByUserId(principal.getId())
                    .map(Issuer::getId)
                    .orElse(null);
        }

        auditLogService.log(principal.getId(), principal.getUsername(), "USER_LOGIN", 
                "Logged in successfully", ipAddress);

        return AuthResponse.builder()
                .token(token)
                .id(principal.getId())
                .username(principal.getUsername())
                .email(principal.getEmail())
                .role(principal.getRole())
                .profileId(profileId)
                .build();
    }
}
