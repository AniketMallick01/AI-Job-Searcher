package com.careerpulse.auth.service;

import com.careerpulse.admin.entity.AuditLog;
import com.careerpulse.admin.repository.AuditLogRepository;
import com.careerpulse.auth.dto.AuthActionRequests;
import com.careerpulse.auth.dto.AuthResponse;
import com.careerpulse.auth.dto.LoginRequest;
import com.careerpulse.auth.dto.RegisterRequest;
import com.careerpulse.auth.entity.Role;
import com.careerpulse.auth.entity.TokenType;
import com.careerpulse.auth.entity.User;
import com.careerpulse.auth.entity.VerificationToken;
import com.careerpulse.auth.repository.UserRepository;
import com.careerpulse.auth.repository.VerificationTokenRepository;
import com.careerpulse.common.exception.BadRequestException;
import com.careerpulse.common.exception.ConflictException;
import com.careerpulse.common.exception.ResourceNotFoundException;
import com.careerpulse.common.exception.UnauthorizedException;
import com.careerpulse.config.AppProperties;
import com.careerpulse.notification.service.EmailService;
import com.careerpulse.security.JwtService;
import com.careerpulse.security.UserPrincipal;
import com.careerpulse.user.entity.UserPreference;
import com.careerpulse.user.entity.UserProfile;
import com.careerpulse.user.repository.UserPreferenceRepository;
import com.careerpulse.user.repository.UserProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Locale;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final VerificationTokenRepository tokenRepository;
    private final UserProfileRepository profileRepository;
    private final UserPreferenceRepository preferenceRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final EmailService emailService;
    private final AppProperties appProperties;

    public AuthService(UserRepository userRepository,
                       VerificationTokenRepository tokenRepository,
                       UserProfileRepository profileRepository,
                       UserPreferenceRepository preferenceRepository,
                       AuditLogRepository auditLogRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService,
                       EmailService emailService,
                       AppProperties appProperties) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.profileRepository = profileRepository;
        this.preferenceRepository = preferenceRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.emailService = emailService;
        this.appProperties = appProperties;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists.");
        }

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.JOB_SEEKER);
        user.setEmailVerified(false);
        user.setEnabled(true);
        user = userRepository.save(user);

        UserProfile profile = new UserProfile();
        profile.setUser(user);
        profile.setProfileCompletionPct(15);
        profileRepository.save(profile);

        UserPreference pref = new UserPreference();
        pref.setUser(user);
        preferenceRepository.save(pref);

        String verifyToken = issueToken(user, TokenType.EMAIL_VERIFY, 24);
        String verifyLink = appProperties.getFrontendUrl() + "/verify-email?token=" + verifyToken;
        emailService.sendEmail(
                user.getEmail(),
                "Verify your CareerPulse AI email",
                "Welcome to CareerPulse AI, " + user.getFullName() + "!\n\nVerify your email address using this link:\n" + verifyLink
        );

        recordAudit(user, "USER_REGISTERED", "User", String.valueOf(user.getId()));
        UserPrincipal principal = new UserPrincipal(user);
        String notice = appProperties.getMail().isEnabled()
                ? "Verification email sent. Please verify your email address."
                : "Account created. SMTP mail is disabled in local mode; you may verify via token or continue exploring.";

        return buildAuthResponse(principal, notice);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.getPassword()));

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UnauthorizedException("Invalid credentials."));
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        recordAudit(user, "USER_LOGIN", "User", String.valueOf(user.getId()));
        return buildAuthResponse(new UserPrincipal(user), null);
    }

    @Transactional(readOnly = true)
    public AuthResponse refreshToken(AuthActionRequests.RefreshTokenRequest request) {
        String token = request.getRefreshToken();
        if (!jwtService.isValidRefreshToken(token)) {
            throw new UnauthorizedException("Invalid or expired refresh token.");
        }
        String email = jwtService.extractEmail(token);
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UnauthorizedException("User not found."));
        if (!user.isEnabled() || user.isAccountLocked()) {
            throw new UnauthorizedException("Account is unavailable.");
        }
        return buildAuthResponse(new UserPrincipal(user), null);
    }

    @Transactional
    public void verifyEmail(String tokenValue) {
        VerificationToken token = tokenRepository.findByTokenAndTokenType(tokenValue, TokenType.EMAIL_VERIFY)
                .orElseThrow(() -> new BadRequestException("Invalid email verification token."));
        if (token.isUsed() || token.isExpired()) {
            throw new BadRequestException("Verification token is expired or already used.");
        }
        User user = token.getUser();
        user.setEmailVerified(true);
        userRepository.save(user);

        token.setUsedAt(LocalDateTime.now());
        tokenRepository.save(token);
        recordAudit(user, "EMAIL_VERIFIED", "User", String.valueOf(user.getId()));
    }

    @Transactional
    public String requestEmailVerification(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        if (user.isEmailVerified()) {
            return "Email is already verified.";
        }
        String verifyToken = issueToken(user, TokenType.EMAIL_VERIFY, 24);
        String verifyLink = appProperties.getFrontendUrl() + "/verify-email?token=" + verifyToken;
        emailService.sendEmail(
                user.getEmail(),
                "Verify your CareerPulse AI email",
                "Please verify your email address:\n" + verifyLink
        );
        return appProperties.getMail().isEnabled()
                ? "Verification email sent."
                : "Verification token generated (mail disabled in this environment).";
    }

    @Transactional
    public void forgotPassword(AuthActionRequests.ForgotPasswordRequest request) {
        userRepository.findByEmailIgnoreCase(request.getEmail().trim()).ifPresent(user -> {
            String resetToken = issueToken(user, TokenType.PASSWORD_RESET, 2);
            String resetLink = appProperties.getFrontendUrl() + "/reset-password?token=" + resetToken;
            emailService.sendEmail(
                    user.getEmail(),
                    "Reset your CareerPulse AI password",
                    "Use the following link within 2 hours to reset your password:\n" + resetLink
            );
            recordAudit(user, "PASSWORD_RESET_REQUESTED", "User", String.valueOf(user.getId()));
        });
    }

    @Transactional
    public void resetPassword(AuthActionRequests.ResetPasswordRequest request) {
        VerificationToken token = tokenRepository.findByTokenAndTokenType(request.getToken(), TokenType.PASSWORD_RESET)
                .orElseThrow(() -> new BadRequestException("Invalid password reset token."));
        if (token.isUsed() || token.isExpired()) {
            throw new BadRequestException("Password reset token is expired or already used.");
        }
        User user = token.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        token.setUsedAt(LocalDateTime.now());
        tokenRepository.save(token);
        recordAudit(user, "PASSWORD_RESET_COMPLETED", "User", String.valueOf(user.getId()));
    }

    private AuthResponse buildAuthResponse(UserPrincipal principal, String notice) {
        String accessToken = jwtService.generateAccessToken(principal);
        String refreshToken = jwtService.generateRefreshToken(principal);
        AuthResponse.UserSummary summary = new AuthResponse.UserSummary(
                principal.getId(),
                principal.getEmail(),
                principal.getFullName(),
                principal.getRole().name(),
                principal.isEmailVerified()
        );
        return new AuthResponse(accessToken, refreshToken, appProperties.getJwt().getExpirationMs(), summary, notice);
    }

    private String issueToken(User user, TokenType type, int hoursValid) {
        byte[] bytes = new byte[36];
        SECURE_RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        VerificationToken token = new VerificationToken();
        token.setUser(user);
        token.setToken(raw);
        token.setTokenType(type);
        token.setExpiresAt(LocalDateTime.now().plusHours(hoursValid));
        tokenRepository.save(token);
        log.debug("Issued {} token for user {}", type, user.getId());
        return raw;
    }

    private void recordAudit(User user, String action, String entityType, String entityId) {
        AuditLog logEntry = new AuditLog();
        logEntry.setUser(user);
        logEntry.setAction(action);
        logEntry.setEntityType(entityType);
        logEntry.setEntityId(entityId);
        auditLogRepository.save(logEntry);
    }
}
