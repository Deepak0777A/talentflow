package com.talentflow.auth_service.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import com.talentflow.auth_service.client.UserServiceClient;
import com.talentflow.auth_service.dtos.*;
import com.talentflow.auth_service.entities.PasswordResetToken;
import com.talentflow.auth_service.entities.RefreshToken;
import com.talentflow.auth_service.entities.Role;
import com.talentflow.auth_service.entities.User;
import com.talentflow.auth_service.exception.AuthenticationFailedException;
import com.talentflow.auth_service.exception.DuplicateResourceException;
import com.talentflow.auth_service.exception.ResourceNotFoundException;
import com.talentflow.auth_service.repository.AuthRepository;
import com.talentflow.auth_service.repository.PasswordResetTokenRepository;
import com.talentflow.auth_service.repository.RefreshTokenRepository;
import com.talentflow.auth_service.security.JwtUtil;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthServiceImpl implements IAuthService {

    private static final String USER_NOT_FOUND = "User not found";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AuthRepository authRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final UserServiceClient userServiceClient;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final ApplicationEventPublisher events;
    private final PasswordResetDelivery resetDelivery;

    @Override
    public AuthResponseDTO registerUser(RegisterRequestDTO request) {
        if (authRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already registered");
        }

        Role role;
        try {
            role = Role.valueOf(request.getRole().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid role. Allowed roles: JOB_SEEKER, RECRUITER");
        }
        if (role == Role.ADMIN) {
            throw new IllegalArgumentException("Self-registration for ADMIN is not allowed");
        }

        User user = new User();
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(role);
        user.setStatus("ACTIVE");
        user.setCreatedAt(now());
        user.setUpdatedAt(now());

        User saved = authRepository.save(user);
        AuthResponseDTO session = issueSession(saved);
        userServiceClient.createUserProfile(saved.getId(), "New User", "Profile created automatically",
                session.getAccessToken());
        return session;
    }

    @Override
    public AuthResponseDTO loginUser(LoginRequestDTO request) {
        User user = authRepository.lockByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found. Please register as JOB_SEEKER or RECRUITER"));
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new AuthenticationFailedException("Invalid email or password");
        }
        return issueSession(user);
    }

    @Override
    public AuthResponseDTO refreshToken(RefreshTokenRequestDTO request) {
        String tokenHash = sha256(request.getRefreshToken());
        RefreshToken previous = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new AuthenticationFailedException("Invalid refresh token"));
        User user = authRepository.lockById(previous.getUserId())
                .orElseThrow(() -> new AuthenticationFailedException("Invalid refresh token"));
        if (refreshTokenRepository.consume(tokenHash, now()) != 1) {
            throw new AuthenticationFailedException("Invalid refresh token");
        }
        return issueSession(user);
    }

    @Override
    public UserResponseDTO getUserDetails(Long userId) {
        User user = authRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(USER_NOT_FOUND));
        return new UserResponseDTO(user.getId(), user.getEmail(), user.getRole().name(), user.getStatus());
    }

    @Override
    public void updatePassword(Long userId, PasswordDTO request) {
        User user = authRepository.lockById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(USER_NOT_FOUND));
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new AuthenticationFailedException("Current password is incorrect");
        }
        changePassword(user, request.getNewPassword());
        passwordResetTokenRepository.deleteByUserId(userId);
    }

    @Override
    public void requestPasswordReset(PasswordResetRequestDTO request) {
        if (!resetDelivery.isConfigured()) {
            return;
        }
        authRepository.lockByEmail(request.getEmail()).ifPresent(user -> {
            passwordResetTokenRepository.deleteByUserId(user.getId());
            String code = newOpaqueToken();
            passwordResetTokenRepository.save(PasswordResetToken.builder()
                    .userId(user.getId())
                    .tokenHash(sha256(code))
                    .expiresAt(now().plusMinutes(30))
                    .build());
            events.publishEvent(new PasswordResetDelivery.Request(user.getEmail(), code));
        });
    }

    @Override
    public void resetPassword(PasswordResetConfirmDTO request) {
        PasswordResetToken token = passwordResetTokenRepository
                .findByTokenHashAndUsedFalseAndExpiresAtAfter(sha256(request.getToken()), now())
                .orElseThrow(AuthServiceImpl::invalidResetToken);
        User user = authRepository.lockById(token.getUserId()).orElseThrow(AuthServiceImpl::invalidResetToken);
        if (passwordResetTokenRepository.consume(token.getId(), now()) != 1) {
            throw invalidResetToken();
        }
        changePassword(user, request.getNewPassword());
    }

    @Override
    public void deleteUser(Long userId) {
        User user = authRepository.lockById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(USER_NOT_FOUND));
        refreshTokenRepository.revokeAllByUserId(userId);
        passwordResetTokenRepository.deleteByUserId(userId);
        authRepository.delete(user);
        userServiceClient.deleteUserProfile(userId);
    }

    @Override
    public void logout(String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            refreshTokenRepository.consume(sha256(refreshToken), now());
        }
    }

    private void changePassword(User user, String password) {
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setUpdatedAt(now());
        authRepository.save(user);
        refreshTokenRepository.revokeAllByUserId(user.getId());
    }

    private AuthResponseDTO issueSession(User user) {
        String refreshToken = newOpaqueToken();
        refreshTokenRepository.save(RefreshToken.builder()
                .tokenHash(sha256(refreshToken))
                .userId(user.getId())
                .expiresAt(now().plusDays(7))
                .build());
        return new AuthResponseDTO(jwtUtil.generateAccessToken(user.getId(), user.getRole().name()),
                refreshToken, user.getRole().name(), user.getId());
    }

    private static IllegalArgumentException invalidResetToken() {
        return new IllegalArgumentException("Invalid or expired password reset token");
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    private static String newOpaqueToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
