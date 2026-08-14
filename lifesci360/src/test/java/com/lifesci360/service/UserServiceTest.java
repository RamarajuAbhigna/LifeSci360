package com.lifesci360.service;

import com.lifesci360.constant.*;
import com.lifesci360.dto.*;
import com.lifesci360.exception.BadRequestException;
import com.lifesci360.exception.ResourceNotFoundException;
import com.lifesci360.exception.UnauthorizedException;
import com.lifesci360.model.OtpVerification;
import com.lifesci360.model.RefreshToken;
import com.lifesci360.model.Role;
import com.lifesci360.model.User;
import com.lifesci360.model.SiteAllocation;
import com.lifesci360.model.Protocol;
import com.lifesci360.model.Patient;
import com.lifesci360.model.Visit;
import com.lifesci360.repository.*;
import com.lifesci360.security.CustomUserDetails;
import com.lifesci360.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private SiteRepository siteRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtTokenProvider tokenProvider;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private EmailService emailService;
    @Mock
    private OtpVerificationRepository otpVerificationRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private SiteAllocationRepository siteAllocationRepository;
    @Mock
    private ProtocolRepository protocolRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private SampleRepository sampleRepository;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private VisitRepository visitRepository;
    @Mock
    private SecurityContext securityContext;
    @Mock
    private Authentication authentication;

    @InjectMocks
    private UserService userService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        ReflectionTestUtils.setField(userService, "refreshTokenDurationMs", 3600000L);
        ReflectionTestUtils.setField(userService, "appMode", "development");
    }

    private void mockAuthentication(String username, String role) {
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        lenient().when(authentication.getName()).thenReturn(username);
        List<GrantedAuthority> authorities = Collections.singletonList(new SimpleGrantedAuthority(role));
        lenient().doReturn(authorities).when(authentication).getAuthorities();
        SecurityContextHolder.setContext(securityContext);
    }

    // Tests UserService.registerUser()
    @Test
    void shouldRegisterUserSuccessfully() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("newuser");
        req.setEmail("new@example.com");
        req.setFirstName("First");
        req.setLastName("Last");
        req.setRoleName("ROLE_RESEARCH_SCIENTIST");
        req.setPhoneNumber("9876543210");

        Role role = new Role(1L, com.lifesci360.constant.RoleName.ROLE_RESEARCH_SCIENTIST);
        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(roleRepository.findByName(com.lifesci360.constant.RoleName.ROLE_RESEARCH_SCIENTIST)).thenReturn(Optional.of(role));
        when(passwordEncoder.encode(anyString())).thenReturn("hashedPassword");

        User user = User.builder()
                .id("USR-0001")
                .username("newuser")
                .email("new@example.com")
                .role(role)
                .status(UserStatus.PASSWORD_RESET_REQUIRED)
                .build();
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserDto result = userService.registerUser(req);
        assertNotNull(result);
        assertEquals("newuser", result.getUsername());
        verify(emailService).sendAccountCreationNotification(eq("new@example.com"), anyString());
        verify(auditLogService).log(eq("USER_REGISTER"), anyString());
    }

    // Tests UserService.updateUser()
    @Test
    void shouldUpdateUserSuccessfully() {
        Role role = new Role(1L, com.lifesci360.constant.RoleName.ROLE_RESEARCH_SCIENTIST);
        User user = User.builder()
                .id("USR-0001")
                .username("testuser")
                .email("test@example.com")
                .phoneNumber("9876543210")
                .firstName("Old")
                .lastName("User")
                .role(role)
                .status(UserStatus.ACTIVE)
                .build();

        when(userRepository.findById("USR-0001")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserUpdateRequest req = new UserUpdateRequest();
        req.setEmail("new@example.com");
        req.setPhoneNumber("9876543210");
        req.setFirstName("New");
        req.setLastName("User");
        req.setRoleName("ROLE_RESEARCH_SCIENTIST");
        req.setStatus(UserStatus.ACTIVE);

        UserDto result = userService.updateUser("USR-0001", req);
        assertNotNull(result);
        assertEquals("test@example.com", result.getEmail());
    }

    // Tests UserService.changePassword()
    @Test
    void shouldChangePasswordSuccessfully() {
        mockAuthentication("testuser", "ROLE_RESEARCH_SCIENTIST");

        User user = User.builder().username("testuser").password("encodedOld").build();
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("oldPass", "encodedOld")).thenReturn(true);
        when(passwordEncoder.encode("newPass")).thenReturn("encodedNew");

        ChangePasswordRequest req = new ChangePasswordRequest();
        req.setOldPassword("oldPass");
        req.setNewPassword("newPass");
        assertDoesNotThrow(() -> userService.changePassword(req));
        verify(userRepository).save(user);
    }

    // Tests UserService.login()
    @Test
    void shouldLoginSuccessfully() {
        AuthRequest req = new AuthRequest();
        req.setUsername("testuser");
        req.setPassword("password");
        Authentication auth = mock(Authentication.class);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);

        User user = User.builder().username("testuser").role(new Role(1L, com.lifesci360.constant.RoleName.ROLE_RESEARCH_SCIENTIST)).build();
        CustomUserDetails userDetails = new CustomUserDetails(user);
        when(auth.getPrincipal()).thenReturn(userDetails);
        when(tokenProvider.generateToken(auth)).thenReturn("jwtToken");

        RefreshToken refreshToken = RefreshToken.builder().token("refreshToken").build();
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenReturn(refreshToken);

        AuthResponse response = userService.login(req);
        assertNotNull(response);
        assertEquals("jwtToken", response.getToken());
        assertEquals("refreshToken", response.getRefreshToken());
    }

    // Tests UserService.refreshAccessToken()
    @Test
    void shouldRefreshAccessTokenSuccessfully() {
        User user = User.builder().username("testuser").role(new Role(1L, com.lifesci360.constant.RoleName.ROLE_RESEARCH_SCIENTIST)).build();
        RefreshToken refreshToken = RefreshToken.builder()
                .token("oldRefreshToken")
                .user(user)
                .expiryDate(Instant.now().plusSeconds(60))
                .build();

        when(refreshTokenRepository.findByToken("oldRefreshToken")).thenReturn(Optional.of(refreshToken));
        when(tokenProvider.generateTokenFromUsername("testuser")).thenReturn("newJwtToken");
        
        RefreshToken newRefreshToken = RefreshToken.builder().token("newRefreshToken").build();
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenReturn(newRefreshToken);

        TokenRefreshRequest req = new TokenRefreshRequest();
        req.setRefreshToken("oldRefreshToken");
        AuthResponse response = userService.refreshAccessToken(req);

        assertNotNull(response);
        assertEquals("newJwtToken", response.getToken());
        assertEquals("newRefreshToken", response.getRefreshToken());
    }

    // Tests UserService.logout()
    @Test
    void shouldLogoutSuccessfully() {
        mockAuthentication("testuser", "ROLE_RESEARCH_SCIENTIST");
        User user = User.builder().username("testuser").build();
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));

        assertDoesNotThrow(() -> userService.logout());
        verify(refreshTokenRepository).deleteByUser(user);
    }

    // Tests UserService.getAllUsers()
    @Test
    void shouldGetAllUsersSuccessfully() {
        User user = User.builder().id("USR-0001").role(new Role(1L, com.lifesci360.constant.RoleName.ROLE_RESEARCH_SCIENTIST)).build();
        when(userRepository.findAll()).thenReturn(Collections.singletonList(user));

        List<UserDto> all = userService.getAllUsers();
        assertNotNull(all);
        assertEquals(1, all.size());
    }

    // Tests UserService.generateForgotPasswordOtp()
    @Test
    void shouldGenerateForgotPasswordOtpSuccessfully() {
        User user = User.builder().email("test@example.com").build();
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));

        ForgotPasswordRequest req = new ForgotPasswordRequest();
        req.setEmail("test@example.com");
        ForgotPasswordResponse response = userService.generateForgotPasswordOtp(req);
        assertNotNull(response);
        verify(emailService).sendOtp(eq("test@example.com"), anyString());
    }

    // Tests UserService.verifyOtp()
    @Test
    void shouldVerifyOtpSuccessfully() {
        OtpVerification verification = OtpVerification.builder()
                .otpCode("123456")
                .expiryDate(LocalDateTime.now().plusMinutes(5))
                .verified(false)
                .build();
        when(otpVerificationRepository.findTopByEmailAndVerifiedFalseOrderByCreatedAtDesc("test@example.com")).thenReturn(Optional.of(verification));

        VerifyOtpRequest req = new VerifyOtpRequest();
        req.setEmail("test@example.com");
        req.setOtp("123456");
        assertDoesNotThrow(() -> userService.verifyOtp(req));
        assertTrue(verification.isVerified());
    }

    // Tests UserService.resetPasswordWithOtp()
    @Test
    void shouldResetPasswordWithOtpSuccessfully() {
        User user = User.builder().email("test@example.com").build();
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));

        OtpVerification verification = OtpVerification.builder()
                .otpCode("123456")
                .expiryDate(LocalDateTime.now().plusMinutes(5))
                .verified(true)
                .build();
        when(otpVerificationRepository.findTopByEmailOrderByCreatedAtDesc("test@example.com")).thenReturn(Optional.of(verification));

        ResetPasswordOtpRequest req = new ResetPasswordOtpRequest();
        req.setEmail("test@example.com");
        req.setOtp("123456");
        req.setNewPassword("newPassword");
        assertDoesNotThrow(() -> userService.resetPasswordWithOtp(req));
    }

    @Test
    void shouldDeleteUserSuccessfully() {
        mockAuthentication("admin", "ROLE_ADMIN");

        User user = User.builder().id("USR-0001").username("testuser").email("test@example.com").build();
        when(userRepository.findById("USR-0001")).thenReturn(Optional.of(user));

        assertDoesNotThrow(() -> userService.deleteUser("USR-0001"));
        verify(userRepository).save(any(User.class));
    }

    @Test
    void shouldThrowBadRequestWhenDeletingSelf() {
        mockAuthentication("admin", "ROLE_ADMIN");

        User user = User.builder().id("USR-0001").username("admin").email("admin@example.com").build();
        when(userRepository.findById("USR-0001")).thenReturn(Optional.of(user));

        BadRequestException ex = assertThrows(BadRequestException.class, () -> userService.deleteUser("USR-0001"));
        assertEquals("Cannot delete the currently logged-in user", ex.getMessage());
        verify(userRepository, never()).delete(any());
    }

    // Tests UserService.getInvestigatorOverview()
    @Test
    void shouldGetInvestigatorOverviewSuccessfully() {
        User investigator = User.builder()
                .id("USR-0001")
                .firstName("Investigator")
                .lastName("One")
                .role(new Role(1L, com.lifesci360.constant.RoleName.ROLE_INVESTIGATOR))
                .build();
        when(userRepository.findById("USR-0001")).thenReturn(Optional.of(investigator));
        when(siteAllocationRepository.findByInvestigator(investigator)).thenReturn(Collections.emptyList());
        when(protocolRepository.findDistinctByInvestigatorId("USR-0001")).thenReturn(Collections.emptyList());

        InvestigatorOverviewDto dto = userService.getInvestigatorOverview("USR-0001");
        assertNotNull(dto);
        assertEquals("Investigator One", dto.getInvestigatorName());
    }

    @Test
    void shouldThrowBadRequestWhenRegisterOrUpdateUserWithInvalidPhoneNumber() {
        String[] invalidPhones = {
            "1234567890", // starts with 1
            "987654321",  // less than 10 digits
            "98765432101", // more than 10 digits
            "98A6543210", // contains alphabet
            "98765-43210", // contains special character
            "98765 43210", // contains space
            "",           // empty
            null          // null
        };

        for (String phone : invalidPhones) {
            RegisterRequest regReq = new RegisterRequest();
            regReq.setUsername("newuser");
            regReq.setEmail("new@example.com");
            regReq.setFirstName("First");
            regReq.setLastName("Last");
            regReq.setRoleName("ROLE_RESEARCH_SCIENTIST");
            regReq.setPhoneNumber(phone);

            assertThrows(BadRequestException.class, () -> userService.registerUser(regReq));

            UserUpdateRequest updateReq = new UserUpdateRequest();
            updateReq.setEmail("new@example.com");
            updateReq.setPhoneNumber(phone);
            updateReq.setFirstName("New");
            updateReq.setLastName("User");
            updateReq.setRoleName("ROLE_RESEARCH_SCIENTIST");
            updateReq.setStatus(UserStatus.ACTIVE);
            User user = User.builder().id("USR-0001").build();
            lenient().when(userRepository.findById("USR-0001")).thenReturn(Optional.of(user));
            assertThrows(BadRequestException.class, () -> userService.updateUser("USR-0001", updateReq));
        }
    }

    @Test
    void shouldGetDeletedUsersSuccessfully() {
        User deletedUser = User.builder()
                .id("USR-9999")
                .username("deleteduser")
                .email("deleted@example.com")
                .role(new Role(1L, com.lifesci360.constant.RoleName.ROLE_INVESTIGATOR))
                .status(UserStatus.LOCKED)
                .build();
        when(userRepository.findAllDeleted()).thenReturn(Collections.singletonList(deletedUser));

        List<com.lifesci360.dto.UserDto> results = userService.getDeletedUsers();
        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals("USR-9999", results.get(0).getId());
        assertEquals("deleteduser", results.get(0).getUsername());
    }
}
