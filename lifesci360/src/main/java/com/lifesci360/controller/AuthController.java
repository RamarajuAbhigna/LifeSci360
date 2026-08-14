package com.lifesci360.controller;

import com.lifesci360.dto.*;
import com.lifesci360.model.User;
import com.lifesci360.repository.UserRepository;
import com.lifesci360.security.CustomUserDetails;
import com.lifesci360.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Authentication & Access Management APIs — Login, logout, password management, and OTP-based password recovery")
@Slf4j
public class AuthController {

    private final UserService userService;
    private final UserRepository userRepository;

    public AuthController(UserService userService, UserRepository userRepository) {
        this.userService = userService;
        this.userRepository = userRepository;
    }

    @PostMapping("/login")
    @Operation(
        summary = "Authenticate user and generate access/refresh tokens",
        description = "Accepts username (or email) and password. Returns a JWT access token and a refresh token on success."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Login successful — JWT tokens returned",
            content = @Content(schema = @Schema(implementation = AuthResponse.class))),
        @ApiResponse(responseCode = "400", description = "Validation error — missing or invalid fields", content = @Content),
        @ApiResponse(responseCode = "401", description = "Invalid credentials", content = @Content)
    })
    public ResponseEntity<AuthResponse> authenticateUser(@Valid @RequestBody AuthRequest authRequest) {
        log.info("Received request to login user: {}", authRequest.getUsername());
        AuthResponse response = userService.login(authRequest);
        log.info("User {} successfully authenticated.", authRequest.getUsername());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    @Operation(
        summary = "Refresh access token using refresh token",
        description = "Exchanges a valid refresh token for a new access token. The refresh token must not be expired."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Access token refreshed successfully",
            content = @Content(schema = @Schema(implementation = AuthResponse.class))),
        @ApiResponse(responseCode = "400", description = "Missing or invalid refresh token", content = @Content),
        @ApiResponse(responseCode = "401", description = "Refresh token expired or not found", content = @Content)
    })
    public ResponseEntity<AuthResponse> refreshAccessToken(@Valid @RequestBody TokenRefreshRequest refreshRequest) {
        log.info("Received request to refresh token.");
        AuthResponse response = userService.refreshAccessToken(refreshRequest);
        log.info("Token refreshed successfully.");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/register")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Register a new user (Admin only)",
        description = "Creates a new user account with the specified role. A temporary password is auto-generated if not provided. " +
            "assignedHomeSiteId is required for INVESTIGATOR and LAB_TECHNICIAN roles."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "User created successfully — temporary password shown in response",
            content = @Content(schema = @Schema(implementation = UserDto.class))),
        @ApiResponse(responseCode = "400", description = "Validation error — missing required fields or invalid role", content = @Content),
        @ApiResponse(responseCode = "401", description = "Unauthorized — JWT token missing or invalid", content = @Content),
        @ApiResponse(responseCode = "403", description = "Forbidden — only ADMIN can register users", content = @Content),
        @ApiResponse(responseCode = "409", description = "Conflict — username or email already exists", content = @Content)
    })
    public ResponseEntity<UserDto> registerUser(@Valid @RequestBody RegisterRequest registerRequest) {
        log.info("Received request to register new user: {} with role: {}", registerRequest.getUsername(), registerRequest.getRoleName());
        UserDto registeredUser = userService.registerUser(registerRequest);
        log.info("User {} registered successfully.", registerRequest.getUsername());
        return new ResponseEntity<>(registeredUser, HttpStatus.CREATED);
    }

    @PostMapping("/logout")
    @Operation(
        summary = "Logout user and invalidate refresh token",
        description = "Invalidates the refresh token associated with the currently authenticated session."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Logged out successfully"),
        @ApiResponse(responseCode = "401", description = "Unauthorized — user not authenticated", content = @Content)
    })
    public ResponseEntity<String> logoutUser() {
        log.info("Received request to logout user.");
        userService.logout();
        log.info("User logged out successfully.");
        return ResponseEntity.ok("User logged out successfully");
    }

    @GetMapping("/me")
    @Operation(
        summary = "Get current authenticated user profile",
        description = "Returns the profile of the currently logged-in user based on the JWT Bearer token."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Authenticated user profile returned",
            content = @Content(schema = @Schema(implementation = UserDto.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized — JWT token missing or invalid", content = @Content)
    })
    public ResponseEntity<UserDto> getCurrentUser() {
        log.info("Received request to fetch current authenticated user profile.");
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            log.warn("Fetch current profile request failed: anonymous or unauthenticated user.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        User user = userDetails.getUser();

        UserDto userDto = UserDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .roleName(user.getRole().getName().name())
                .enabled(user.isEnabled())
                .phoneNumber(user.getPhoneNumber())
                .status(user.getStatus())
                .assignedHomeSiteId(user.getAssignedSite() != null ? user.getAssignedSite().getSiteId() : null)
                .assignedHomeSiteName(user.getAssignedSite() != null ? user.getAssignedSite().getName() : null)
                .build();

        log.info("Profile fetched successfully for user: {}", user.getUsername());
        return ResponseEntity.ok(userDto);
    }

    @PostMapping("/change-password")
    @Operation(
        summary = "Change password (requires authentication)",
        description = "Allows an authenticated user to change their own password by providing their current password and a new password."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Password changed successfully — no content returned"),
        @ApiResponse(responseCode = "400", description = "Validation error — password too short or missing", content = @Content),
        @ApiResponse(responseCode = "401", description = "Unauthorized — current password incorrect or JWT invalid", content = @Content)
    })
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest changePasswordRequest) {
        log.info("Received request to change password.");
        userService.changePassword(changePasswordRequest);
        log.info("Password changed successfully.");
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/forgot-password")
    @Operation(
        summary = "Initiate forgot password flow — sends OTP to email",
        description = "Sends a one-time password (OTP) to the provided email address. In development mode, the OTP is also returned in the response body."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OTP sent successfully (or returned in dev mode)",
            content = @Content(schema = @Schema(implementation = ForgotPasswordResponse.class))),
        @ApiResponse(responseCode = "400", description = "Invalid email format", content = @Content),
        @ApiResponse(responseCode = "404", description = "Email not found in the system", content = @Content)
    })
    public ResponseEntity<ForgotPasswordResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        log.info("Received request to generate forgot password OTP for email: {}", request.getEmail());
        ForgotPasswordResponse response = userService.generateForgotPasswordOtp(request);
        log.info("Forgot password OTP generated successfully for email: {}", request.getEmail());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/verify-otp")
    @Operation(
        summary = "Verify the email OTP",
        description = "Validates the OTP sent to the user's email. OTP must be verified before calling reset-password-otp."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OTP verified successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid or expired OTP", content = @Content),
        @ApiResponse(responseCode = "404", description = "Email not found or no OTP pending", content = @Content)
    })
    public ResponseEntity<String> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        log.info("Received request to verify OTP for email: {}", request.getEmail());
        userService.verifyOtp(request);
        log.info("OTP verified successfully for email: {}", request.getEmail());
        return ResponseEntity.ok("OTP verified successfully");
    }

    @PostMapping("/reset-password-otp")
    @Operation(
        summary = "Reset password using verified OTP",
        description = "Sets a new password for the user after successful OTP verification. The old password is immediately invalidated."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Password reset successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid OTP, unverified OTP, or password too short", content = @Content),
        @ApiResponse(responseCode = "404", description = "Email not found", content = @Content)
    })
    public ResponseEntity<String> resetPasswordWithOtp(@Valid @RequestBody ResetPasswordOtpRequest request) {
        log.info("Received request to reset password with OTP for email: {}", request.getEmail());
        userService.resetPasswordWithOtp(request);
        log.info("Password reset successfully using OTP for email: {}", request.getEmail());
        return ResponseEntity.ok("Password reset successfully");
    }
}
