package com.lifesci360.service;

import com.lifesci360.dto.*;
import com.lifesci360.exception.BadRequestException;
import com.lifesci360.exception.ResourceNotFoundException;
import com.lifesci360.exception.UnauthorizedException;
import com.lifesci360.model.*;
import com.lifesci360.constant.*;
import com.lifesci360.constant.RoleName;
import com.lifesci360.repository.*;
import com.lifesci360.security.CustomUserDetails;
import com.lifesci360.security.JwtTokenProvider;
import com.lifesci360.model.OtpVerification;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class UserService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final SiteRepository siteRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final AuditLogService auditLogService;
    private final EmailService emailService;
    private final OtpVerificationRepository otpVerificationRepository;
    private final NotificationService notificationService;
    private final SiteAllocationRepository siteAllocationRepository;
    private final ProtocolRepository protocolRepository;
    private final PatientRepository patientRepository;
    private final SampleRepository sampleRepository;
    private final NotificationRepository notificationRepository;
    private final VisitRepository visitRepository;

    @Value("${lifesci360.jwt.refresh-expiration}")
    private long refreshTokenDurationMs;

    @Value("${app.mode:development}")
    private String appMode;

    public UserService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       SiteRepository siteRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtTokenProvider tokenProvider,
                       AuditLogService auditLogService,
                       EmailService emailService,
                       OtpVerificationRepository otpVerificationRepository,
                       NotificationService notificationService,
                       SiteAllocationRepository siteAllocationRepository,
                       ProtocolRepository protocolRepository,
                       PatientRepository patientRepository,
                       SampleRepository sampleRepository,
                       NotificationRepository notificationRepository,
                       VisitRepository visitRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.siteRepository = siteRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.tokenProvider = tokenProvider;
        this.auditLogService = auditLogService;
        this.emailService = emailService;
        this.otpVerificationRepository = otpVerificationRepository;
        this.notificationService = notificationService;
        this.siteAllocationRepository = siteAllocationRepository;
        this.protocolRepository = protocolRepository;
        this.patientRepository = patientRepository;
        this.sampleRepository = sampleRepository;
        this.notificationRepository = notificationRepository;
        this.visitRepository = visitRepository;
    }

    @Transactional
    public UserDto registerUser(RegisterRequest request) {
        if ("production".equalsIgnoreCase(appMode) && request.getEmail() != null
                && request.getEmail().endsWith("@lifesci360.test")) {
            throw new BadRequestException("Dummy email registration is not allowed in production mode");
        }

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BadRequestException("Username is already taken");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email is already in use");
        }
        com.lifesci360.validation.PhoneValidator.validatePhoneNumber(request.getPhoneNumber());
        if (userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new BadRequestException("Phone number is already in use");
        }

        RoleName roleName;
        try {
            roleName = RoleName.valueOf(request.getRoleName().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid role name: " + request.getRoleName());
        }

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found in system: " + roleName));

        Site assignedSite = null;
        if (RoleName.ROLE_INVESTIGATOR.equals(roleName) || RoleName.ROLE_LAB_TECHNICIAN.equals(roleName)) {
            if (request.getAssignedHomeSiteId() == null || request.getAssignedHomeSiteId().isBlank()) {
                throw new BadRequestException("Investigators and Lab Technicians must be assigned to a clinical site.");
            }
            assignedSite = siteRepository.findById(request.getAssignedHomeSiteId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Assigned clinical site not found: " + request.getAssignedHomeSiteId()));
        }

        String tempPassword = generateCompliantTempPassword();

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(tempPassword))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .role(role)
                .phoneNumber(request.getPhoneNumber())
                .status(UserStatus.PASSWORD_RESET_REQUIRED)
                .enabled(true)
                .assignedSite(assignedSite)
                .build();

        User savedUser = userRepository.save(user);

        if (RoleName.ROLE_INVESTIGATOR.equals(roleName) && assignedSite != null) {
            SiteAllocation allocation = SiteAllocation.builder()
                    .site(assignedSite)
                    .investigator(savedUser)
                    .status(SiteStatus.ACTIVE)
                    .build();
            siteAllocationRepository.save(allocation);
        }

        auditLogService.log("USER_REGISTER",
                "Registered user " + savedUser.getUsername() + " with role " + role.getName());

        if (tempPassword != null) {
            emailService.sendAccountCreationNotification(savedUser.getEmail(), tempPassword);
        }

        UserDto dto = mapToDto(savedUser);
        if (tempPassword != null) {
            dto.setTemporaryPassword(tempPassword);
        }
        return dto;
    }

    @Transactional
    public UserDto updateUser(String id, UserUpdateRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));

        // email and roleName are IMMUTABLE after creation.
        // Any values sent in the request for these fields are silently ignored;
        // the existing database values are always preserved.
        String oldPhone = user.getPhoneNumber();
        UserStatus oldStatus = user.getStatus();
        com.lifesci360.validation.PhoneValidator.validatePhoneNumber(request.getPhoneNumber());

        if (!oldPhone.equals(request.getPhoneNumber()) && userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new BadRequestException("Phone number is already in use");
        }

        // Keep the existing role — role is locked after creation.
        Role existingRole = user.getRole();
        RoleName roleName = existingRole.getName();

        // Handle assigned site update if provided by Admin
        Site assignedSite = user.getAssignedSite();
        String oldSiteId = assignedSite != null ? assignedSite.getSiteId() : null;
        String newSiteId = request.getAssignedHomeSiteId();

        if (newSiteId != null && !newSiteId.isBlank() && !newSiteId.equalsIgnoreCase(oldSiteId)) {
            Site newSite = siteRepository.findById(newSiteId)
                    .orElseThrow(() -> new ResourceNotFoundException("Site not found with ID: " + newSiteId));
            user.setAssignedSite(newSite);
            assignedSite = newSite;
            auditLogService.log("USER_SITE_CHANGE",
                    "Updated assigned site for user " + user.getUsername() + " to " + newSite.getName() + " (" + newSite.getSiteId() + ")");

            if (oldSiteId != null) {
                siteAllocationRepository.findByInvestigator(user).forEach(alloc -> {
                    if (alloc.getSite() != null && alloc.getSite().getSiteId().equalsIgnoreCase(oldSiteId) && alloc.getStatus() == SiteStatus.ACTIVE) {
                        alloc.setStatus(SiteStatus.INACTIVE);
                        siteAllocationRepository.save(alloc);
                    }
                });
            }
        }

        // Only update the mutable fields: name, phone, status.
        user.setPhoneNumber(request.getPhoneNumber());
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setStatus(request.getStatus());

        User updatedUser = userRepository.save(user);

        // Ensure site allocation stays active for investigator (new site or existing site)
        if (RoleName.ROLE_INVESTIGATOR.equals(roleName) && assignedSite != null) {
            Optional<SiteAllocation> existingAllocation = siteAllocationRepository.findBySiteAndInvestigator(assignedSite, updatedUser);
            if (existingAllocation.isEmpty()) {
                SiteAllocation allocation = SiteAllocation.builder()
                        .site(assignedSite)
                        .investigator(updatedUser)
                        .status(SiteStatus.ACTIVE)
                        .build();
                siteAllocationRepository.save(allocation);
            }
        }

        if (!oldPhone.equals(request.getPhoneNumber()) ||
                !user.getFirstName().equals(request.getFirstName()) || !user.getLastName().equals(request.getLastName())) {
            auditLogService.log("USER_UPDATE", "Updated details for user " + user.getUsername());
        }
        if (!oldStatus.equals(user.getStatus())) {
            auditLogService.log("USER_STATUS_CHANGE",
                    "Changed status for user " + user.getUsername() + " from " + oldStatus + " to " + user.getStatus());
            if (UserStatus.LOCKED.equals(user.getStatus())) {
                auditLogService.log("ACCOUNT_LOCK", "Locked account for user " + user.getUsername());
            } else if (UserStatus.LOCKED.equals(oldStatus)) {
                auditLogService.log("ACCOUNT_UNLOCK", "Unlocked account for user " + user.getUsername());
            }
        }

        return mapToDto(updatedUser);
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        log.info("changePassword: User {} is changing their password.", username);
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            log.warn("changePassword failed: Old password mismatch for user: {}", username);
            throw new BadRequestException("Invalid old password");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);

        auditLogService.log("PASSWORD_CHANGE", "Successfully changed password for user: " + user.getUsername());
        log.info("changePassword: Password successfully changed for user: {}", username);
    }

    @Transactional
    public AuthResponse login(AuthRequest request) {
        log.info("login: Attempting login for user: {}", request.getUsername());
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));

        SecurityContextHolder.getContext().setAuthentication(authentication);

        String jwt = tokenProvider.generateToken(authentication);
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        User user = userDetails.getUser();

        RefreshToken refreshToken = createRefreshToken(user);

        auditLogService.log("USER_LOGIN", "Successfully logged in user: " + user.getUsername());
        log.info("login: Login successful for user: {}", user.getUsername());

        return new AuthResponse(
                jwt,
                refreshToken.getToken(),
                user.getUsername(),
                user.getEmail(),
                user.getRole().getName().name());
    }

    @Transactional
    public AuthResponse refreshAccessToken(TokenRefreshRequest request) {
        log.info("refreshAccessToken: Attempting token refresh.");
        String requestRefreshToken = request.getRefreshToken();

        return refreshTokenRepository.findByToken(requestRefreshToken)
                .map(this::verifyExpiration)
                .map(RefreshToken::getUser)
                .map(user -> {
                    String token = tokenProvider.generateTokenFromUsername(user.getUsername());
                    RefreshToken newRefreshToken = rotateRefreshToken(requestRefreshToken);

                    auditLogService.log("TOKEN_REFRESH", "Refreshed access token for user: " + user.getUsername());
                    log.info("refreshAccessToken: Successfully refreshed access token for user: {}", user.getUsername());

                    return new AuthResponse(
                            token,
                            newRefreshToken.getToken(),
                            user.getUsername(),
                            user.getEmail(),
                            user.getRole().getName().name());
                })
                .orElseThrow(() -> {
                    log.warn("refreshAccessToken failed: Refresh token is not database registered.");
                    return new UnauthorizedException("Refresh token is not database registered!");
                });
    }

    @Transactional
    public void logout() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        log.info("logout: Logging out user: {}", username);
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        refreshTokenRepository.deleteByUser(user);
        auditLogService.log("USER_LOGOUT", "User logged out: " + username);
        log.info("logout: User {} logged out successfully.", username);
    }

    @Transactional(readOnly = true)
    public List<UserDto> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<UserDto> getDeletedUsers() {
        return userRepository.findAllDeleted().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    private static final String TEMP_PASSWORD_UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String TEMP_PASSWORD_LOWER = "abcdefghijklmnopqrstuvwxyz";
    private static final String TEMP_PASSWORD_DIGITS = "0123456789";
    private static final String TEMP_PASSWORD_SPECIAL = "@$!%*?&#^()_+-=";
    private static final String TEMP_PASSWORD_ALL = TEMP_PASSWORD_UPPER + TEMP_PASSWORD_LOWER + TEMP_PASSWORD_DIGITS + TEMP_PASSWORD_SPECIAL;
    private static final java.security.SecureRandom TEMP_PASSWORD_RANDOM = new java.security.SecureRandom();

    /**
     * Generates a random temporary password that always satisfies {@link com.lifesci360.validation.PasswordPolicy}
     * (at least one uppercase, lowercase, digit, and special character), so a newly registered
     * user's first password already meets the same rule enforced on every later password change.
     */
    private String generateCompliantTempPassword() {
        List<Character> chars = new java.util.ArrayList<>(List.of(
                TEMP_PASSWORD_UPPER.charAt(TEMP_PASSWORD_RANDOM.nextInt(TEMP_PASSWORD_UPPER.length())),
                TEMP_PASSWORD_LOWER.charAt(TEMP_PASSWORD_RANDOM.nextInt(TEMP_PASSWORD_LOWER.length())),
                TEMP_PASSWORD_DIGITS.charAt(TEMP_PASSWORD_RANDOM.nextInt(TEMP_PASSWORD_DIGITS.length())),
                TEMP_PASSWORD_SPECIAL.charAt(TEMP_PASSWORD_RANDOM.nextInt(TEMP_PASSWORD_SPECIAL.length()))
        ));
        for (int i = chars.size(); i < 10; i++) {
            chars.add(TEMP_PASSWORD_ALL.charAt(TEMP_PASSWORD_RANDOM.nextInt(TEMP_PASSWORD_ALL.length())));
        }
        java.util.Collections.shuffle(chars, TEMP_PASSWORD_RANDOM);
        StringBuilder sb = new StringBuilder(chars.size());
        chars.forEach(sb::append);
        return sb.toString();
    }

    private RefreshToken createRefreshToken(User user) {
        refreshTokenRepository.deleteByUser(user);
        refreshTokenRepository.flush();

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .token(UUID.randomUUID().toString())
                .expiryDate(Instant.now().plusMillis(refreshTokenDurationMs))
                .build();

        return refreshTokenRepository.save(refreshToken);
    }

    private RefreshToken rotateRefreshToken(String oldTokenStr) {
        RefreshToken oldToken = refreshTokenRepository.findByToken(oldTokenStr)
                .orElseThrow(() -> new UnauthorizedException("Old refresh token not found"));

        User user = oldToken.getUser();
        refreshTokenRepository.delete(oldToken);
        refreshTokenRepository.flush();

        RefreshToken newToken = RefreshToken.builder()
                .user(user)
                .token(UUID.randomUUID().toString())
                .expiryDate(Instant.now().plusMillis(refreshTokenDurationMs))
                .build();

        return refreshTokenRepository.save(newToken);
    }

    private RefreshToken verifyExpiration(RefreshToken token) {
        if (token.getExpiryDate().compareTo(Instant.now()) < 0) {
            refreshTokenRepository.delete(token);
            throw new UnauthorizedException("Refresh token was expired. Please make a new signin request");
        }
        return token;
    }

    private UserDto mapToDto(User user) {
        String assignedHomeSiteId = null;
        String assignedHomeSiteName = null;
        if (user.getAssignedSite() != null) {
            assignedHomeSiteId = user.getAssignedSite().getSiteId();
            assignedHomeSiteName = user.getAssignedSite().getName();
        }

        return UserDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .roleName(user.getRole().getName().name())
                .enabled(UserStatus.ACTIVE.equals(user.getStatus()))
                .phoneNumber(user.getPhoneNumber())
                .status(user.getStatus())
                .assignedHomeSiteId(assignedHomeSiteId)
                .assignedHomeSiteName(assignedHomeSiteName)
                .build();
    }
    @Transactional
    public ForgotPasswordResponse generateForgotPasswordOtp(ForgotPasswordRequest request) {
        log.info("generateForgotPasswordOtp: Generating password reset OTP for email: {}", request.getEmail());
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + request.getEmail()));

        String otpCode = String.format("%06d", (int) (Math.random() * 900000) + 100000);

        OtpVerification otpVerification = OtpVerification.builder()
                .email(user.getEmail())
                .otpCode(otpCode)
                .expiryDate(LocalDateTime.now().plusMinutes(10))
                .verified(false)
                .build();

        otpVerificationRepository.save(otpVerification);

        emailService.sendOtp(user.getEmail(), otpCode);

        String responseOtp = "development".equalsIgnoreCase(appMode) ? otpCode : null;
        log.info("generateForgotPasswordOtp: Successfully generated OTP for email: {}", request.getEmail());
        return new ForgotPasswordResponse("OTP sent successfully", responseOtp);
    }

    @Transactional
    public void verifyOtp(VerifyOtpRequest request) {
        log.info("verifyOtp: Verifying OTP for email: {}", request.getEmail());
        OtpVerification otpVerification = otpVerificationRepository
                .findTopByEmailAndVerifiedFalseOrderByCreatedAtDesc(request.getEmail())
                .orElseThrow(() -> {
                    log.warn("verifyOtp failed: No active OTP request found for email: {}", request.getEmail());
                    return new BadRequestException("No active OTP request found for this email");
                });

        if (!otpVerification.getOtpCode().equals(request.getOtp())) {
            log.warn("verifyOtp failed: Invalid OTP for email: {}", request.getEmail());
            throw new BadRequestException("Invalid OTP");
        }

        if (otpVerification.getExpiryDate().isBefore(LocalDateTime.now())) {
            log.warn("verifyOtp failed: OTP expired for email: {}", request.getEmail());
            throw new BadRequestException("OTP has expired");
        }

        otpVerification.setVerified(true);
        otpVerificationRepository.save(otpVerification);
        log.info("verifyOtp: OTP verified successfully for email: {}", request.getEmail());
    }

    @Transactional
    public void resetPasswordWithOtp(ResetPasswordOtpRequest request) {
        log.info("resetPasswordWithOtp: Resetting password using OTP for email: {}", request.getEmail());
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + request.getEmail()));

        OtpVerification otpVerification = otpVerificationRepository
                .findTopByEmailOrderByCreatedAtDesc(request.getEmail())
                .orElseThrow(() -> {
                    log.warn("resetPasswordWithOtp failed: No OTP request found for email: {}", request.getEmail());
                    return new BadRequestException("No OTP request found for this email");
                });

        if (!otpVerification.getOtpCode().equals(request.getOtp())) {
            log.warn("resetPasswordWithOtp failed: Invalid OTP for email: {}", request.getEmail());
            throw new BadRequestException("Invalid OTP");
        }

        if (!otpVerification.isVerified()) {
            log.warn("resetPasswordWithOtp failed: OTP not verified yet for email: {}", request.getEmail());
            throw new BadRequestException("OTP has not been verified yet");
        }

        if (otpVerification.getExpiryDate().isBefore(LocalDateTime.now())) {
            log.warn("resetPasswordWithOtp failed: OTP has expired for email: {}", request.getEmail());
            throw new BadRequestException("OTP has expired");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);

        refreshTokenRepository.deleteByUser(user);

        auditLogService.log("PASSWORD_RESET_OTP",
                "Successfully reset password via OTP for user: " + user.getUsername());
        log.info("resetPasswordWithOtp: Password successfully reset using OTP for email: {}", request.getEmail());
    }

    @Transactional
    public void deleteUser(String id) {
        log.info("deleteUser: Deleting user with ID: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && user.getUsername().equalsIgnoreCase(auth.getName())) {
            log.warn("deleteUser failed: Cannot delete self.");
            throw new BadRequestException("Cannot delete the currently logged-in user");
        }

        if (protocolRepository.existsByCreatedBy(user.getUsername()) || protocolRepository.existsByCreatedBy(user.getId())) {
            throw new BadRequestException("Cannot delete user: User has created protocols in the system.");
        }
        if (protocolRepository.existsByInvestigatorIdInAllocations(user.getId())) {
            throw new BadRequestException("Cannot delete user: User is actively allocated to protocols.");
        }
        if (patientRepository.existsByEnrolledBy(user.getId())) {
            throw new BadRequestException("Cannot delete user: User has enrolled patients.");
        }
        if (sampleRepository.existsByCollectedBy(user.getId())) {
            throw new BadRequestException("Cannot delete user: User has collected samples.");
        }
        refreshTokenRepository.deleteByUser(user);
        otpVerificationRepository.deleteByEmail(user.getEmail());
        notificationRepository.deleteByUser(user);

        String deletedByUsername = auth != null ? auth.getName() : "SYSTEM";
        LocalDateTime now = LocalDateTime.now();
        siteAllocationRepository.findByInvestigator(user).forEach(alloc -> {
            alloc.setDeleted(true);
            alloc.setDeletedAt(now);
            alloc.setDeletedBy(deletedByUsername);
            siteAllocationRepository.save(alloc);
        });

        String suffix = "_d_" + java.util.UUID.randomUUID().toString().substring(0, 8);
        String username = user.getUsername();
        if (username.length() + suffix.length() > 50) {
            username = username.substring(0, 50 - suffix.length());
        }
        user.setUsername(username + suffix);

        String email = user.getEmail();
        if (email.length() + suffix.length() > 100) {
            email = email.substring(0, 100 - suffix.length());
        }
        user.setEmail(email + suffix);

        String phone = user.getPhoneNumber();
        if (phone != null) {
            if (phone.length() + suffix.length() > 20) {
                phone = phone.substring(0, 20 - suffix.length());
            }
            user.setPhoneNumber(phone + suffix);
        }

        user.setDeleted(true);
        user.setDeletedAt(now);
        user.setDeletedBy(deletedByUsername);
        userRepository.save(user);
        auditLogService.log("USER_DELETION", "Deleted user " + user.getUsername() + " (" + user.getId() + ")");
        log.info("deleteUser: User with ID: {} successfully deleted.", id);
    }

    @Transactional(readOnly = true)
    public InvestigatorOverviewDto getInvestigatorOverview(String investigatorId) {
        User investigator = userRepository.findById(investigatorId)
                .orElseThrow(() -> new ResourceNotFoundException("Investigator not found with ID: " + investigatorId));

        if (investigator.getRole() == null || investigator.getRole().getName() != RoleName.ROLE_INVESTIGATOR) {
            throw new BadRequestException("User with ID " + investigatorId + " is not an Investigator.");
        }

        InvestigatorOverviewDto.SiteOverviewDto siteOverview = null;
        if (investigator.getAssignedSite() != null) {
            siteOverview = InvestigatorOverviewDto.SiteOverviewDto.builder()
                    .siteId(investigator.getAssignedSite().getSiteId())
                    .siteName(investigator.getAssignedSite().getName())
                    .build();
        } else {
            siteOverview = InvestigatorOverviewDto.SiteOverviewDto.builder()
                    .siteId("N/A")
                    .siteName("No assigned site found for this investigator")
                    .build();
        }

        // Filter: Extract only ACTIVE allocation records for the dashboard matrix footprint
        List<SiteAllocation> allocations = siteAllocationRepository.findByInvestigator(investigator).stream()
                .filter(a -> a.getStatus() == SiteStatus.ACTIVE)
                .collect(Collectors.toList());

        List<String> allocationIds;
        if (allocations.isEmpty()) {
            allocationIds = List.of("No active allocations found for this investigator");
        } else {
            allocationIds = allocations.stream()
                    .map(SiteAllocation::getAllocationId)
                    .collect(Collectors.toList());
        }

        List<Protocol> protocols = protocolRepository.findDistinctByInvestigatorId(investigator.getId());
        List<InvestigatorOverviewDto.ProtocolOverviewDto> protocolOverviews;
        if (protocols == null || protocols.isEmpty()) {
            protocolOverviews = List.of(InvestigatorOverviewDto.ProtocolOverviewDto.builder()
                    .protocolId("N/A")
                    .title("No protocols found for this investigator")
                    .build());
        } else {
            protocolOverviews = protocols.stream()
                    .map(p -> InvestigatorOverviewDto.ProtocolOverviewDto.builder()
                            .protocolId(p.getProtocolId())
                            .title(p.getTitle())
                            .build())
                    .collect(Collectors.toList());
        }

        List<PatientDto> patientOverviews = new java.util.ArrayList<>();

        if (protocols != null && !protocols.isEmpty()) {
            List<String> protocolIds = protocols.stream()
                    .map(Protocol::getProtocolId)
                    .collect(Collectors.toList());
            List<Patient> patients = patientRepository.findDistinctByProtocolIdIn(protocolIds);

            if (patients == null || patients.isEmpty()) {
                patientOverviews = List.of(PatientDto.builder()
                        .patientId("N/A")
                        .name("No patients found under associated protocols")
                        .visits(new java.util.ArrayList<>())
                        .build());
            } else {
                List<String> patientIds = patients.stream()
                        .map(Patient::getPatientId)
                        .collect(Collectors.toList());

                List<Visit> databaseVisits = visitRepository.findByPatientPatientIdIn(patientIds);

                Map<String, List<VisitDto>> visitsGroupedByPatient = databaseVisits.stream()
                        .map(v -> VisitDto.builder()
                                .visitId(v.getVisitId())
                                .patientId(v.getPatient().getPatientId())
                                .protocolId(v.getProtocol() != null ? v.getProtocol().getProtocolId() : null)
                                .visitName(v.getVisitName())
                                .visitDate(v.getVisitDate())
                                .status(v.getStatus())
                                .notes(v.getNotes())
                                .build())
                        .filter(vDto -> vDto.getPatientId() != null)
                        .collect(Collectors.groupingBy(VisitDto::getPatientId));

                patientOverviews = patients.stream()
                        .map(pat -> {
                            PatientDto dto = PatientDto.builder()
                                    .patientId(pat.getPatientId())
                                    .name(pat.getName())
                                    .dateOfBirth(pat.getDateOfBirth())
                                    .gender(pat.getGender())
                                    .contactInfo(pat.getContactInfo())
                                    .phoneNumber(pat.getPhoneNumber())
                                    .enrollmentStatus(pat.getEnrollmentStatus())
                                    .protocolId(pat.getProtocol() != null ? pat.getProtocol().getProtocolId() : null)
                                    .protocolTitle(pat.getProtocol() != null ? pat.getProtocol().getTitle() : null)
                                    .enrolledBy(pat.getEnrolledBy())
                                    .enrolledDate(pat.getEnrolledDate())
                                    .createdAt(pat.getCreatedAt())
                                    .build();

                            PatientStatus status = pat.getEnrollmentStatus();
                            if (PatientStatus.ENROLLED.equals(status) || PatientStatus.ACTIVE.equals(status)) {
                                List<VisitDto> patientVisits = visitsGroupedByPatient.getOrDefault(
                                        pat.getPatientId(),
                                        new java.util.ArrayList<>()
                                );
                                dto.setVisits(patientVisits);
                            } else {
                                dto.setVisits(new java.util.ArrayList<>());
                            }

                            return dto;
                        })
                        .collect(Collectors.toList());
            }
        } else {
            patientOverviews = List.of(PatientDto.builder()
                    .patientId("N/A")
                    .name("No patients found under associated protocols")
                    .visits(new java.util.ArrayList<>())
                    .build());
        }

        return InvestigatorOverviewDto.builder()
                .investigatorId(investigator.getId())
                .investigatorName(investigator.getFirstName() + " " + investigator.getLastName())
                .site(siteOverview)
                .allocationIds(allocationIds)
                .protocols(protocolOverviews)
                .patients(patientOverviews)
                .build();
    }
}