package com.nhisentinel.auth.service;

import com.nhisentinel.audit.service.AuditService;
import com.nhisentinel.auth.dto.AuthResponse;
import com.nhisentinel.auth.dto.LoginRequest;
import com.nhisentinel.auth.dto.RegisterRequest;
import com.nhisentinel.auth.dto.UserProfileResponse;
import com.nhisentinel.auth.security.JwtService;
import com.nhisentinel.common.exception.ConflictException;
import com.nhisentinel.common.exception.UnauthorizedException;
import com.nhisentinel.common.security.TenantContext;
import com.nhisentinel.organization.entity.Organization;
import com.nhisentinel.organization.entity.OrganizationMembership;
import com.nhisentinel.organization.entity.Role;
import com.nhisentinel.organization.entity.User;
import com.nhisentinel.organization.repository.OrganizationMembershipRepository;
import com.nhisentinel.organization.repository.OrganizationRepository;
import com.nhisentinel.organization.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;

    public AuthService(
            UserRepository userRepository,
            OrganizationRepository organizationRepository,
            OrganizationMembershipRepository membershipRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuditService auditService) {
        this.userRepository = userRepository;
        this.organizationRepository = organizationRepository;
        this.membershipRepository = membershipRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }

        Organization org = new Organization();
        org.setName(request.organizationName().trim());
        org.setSlug(generateUniqueSlug(request.organizationName()));
        org.setStatus("ACTIVE");
        org = organizationRepository.save(org);

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setFullName(request.fullName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setActive(true);
        user = userRepository.save(user);

        OrganizationMembership membership = new OrganizationMembership();
        membership.setOrganization(org);
        membership.setUser(user);
        membership.setRole(Role.ADMIN);
        membershipRepository.save(membership);

        TenantContext.PrincipalInfo principal = new TenantContext.PrincipalInfo(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                org.getId(),
                org.getName(),
                membership.getRole().name()
        );

        auditService.record(
                org.getId(),
                user.getId(),
                user.getEmail(),
                "ORGANIZATION_REGISTERED",
                "ORGANIZATION",
                org.getId().toString(),
                "SUCCESS",
                Map.of("organizationName", org.getName(), "role", Role.ADMIN.name())
        );

        return buildAuthResponse(principal);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }

        OrganizationMembership membership = membershipRepository.findFirstByUserIdWithDetails(user.getId())
                .orElseThrow(() -> new UnauthorizedException("User does not belong to any active organization"));

        TenantContext.PrincipalInfo principal = new TenantContext.PrincipalInfo(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                membership.getOrganization().getId(),
                membership.getOrganization().getName(),
                membership.getRole().name()
        );

        auditService.record(
                principal.organizationId(),
                principal.userId(),
                principal.email(),
                "USER_LOGIN",
                "USER",
                principal.userId().toString(),
                "SUCCESS",
                Map.of("role", principal.role())
        );

        return buildAuthResponse(principal);
    }

    public UserProfileResponse currentUser() {
        TenantContext.PrincipalInfo principal = TenantContext.require();
        return new UserProfileResponse(
                principal.userId(),
                principal.email(),
                principal.fullName(),
                principal.organizationId(),
                principal.organizationName(),
                principal.role()
        );
    }

    private AuthResponse buildAuthResponse(TenantContext.PrincipalInfo principal) {
        String token = jwtService.generateToken(principal);
        return new AuthResponse(
                token,
                "Bearer",
                new UserProfileResponse(
                        principal.userId(),
                        principal.email(),
                        principal.fullName(),
                        principal.organizationId(),
                        principal.organizationName(),
                        principal.role()
                )
        );
    }

    private String generateUniqueSlug(String name) {
        String base = name.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (base.isEmpty()) {
            base = "org";
        }
        String candidate = base;
        if (organizationRepository.existsBySlug(candidate)) {
            candidate = base + "-" + UUID.randomUUID().toString().substring(0, 8);
        }
        return candidate;
    }
}

