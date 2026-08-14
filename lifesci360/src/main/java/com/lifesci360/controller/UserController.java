package com.lifesci360.controller;

import com.lifesci360.dto.UserDto;
import com.lifesci360.dto.UserUpdateRequest;
import com.lifesci360.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "User Management APIs — Admin-only user administration, password reset, and profile updates")
@Slf4j
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Retrieve a list of all registered users (Admin only)",
        description = "Returns the full list of all user accounts registered in the system."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "User list returned successfully",
            content = @Content(schema = @Schema(implementation = UserDto.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized — JWT token missing or invalid", content = @Content),
        @ApiResponse(responseCode = "403", description = "Forbidden — Admin role required", content = @Content)
    })
    public ResponseEntity<List<UserDto>> getAllUsers() {
        log.info("Received request to fetch all users");
        List<UserDto> users = userService.getAllUsers();
        log.info("Successfully fetched all users. Count: {}", users.size());
        return ResponseEntity.ok(users);
    }

    @GetMapping("/deleted")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Retrieve soft-deleted user accounts (Admin only)",
        description = "Returns user accounts that have been soft-deleted. Deleted accounts are excluded from all normal user endpoints."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Deleted user list returned successfully",
            content = @Content(schema = @Schema(implementation = UserDto.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized — JWT token missing or invalid", content = @Content),
        @ApiResponse(responseCode = "403", description = "Forbidden — Admin role required", content = @Content)
    })
    public ResponseEntity<List<UserDto>> getDeletedUsers() {
        log.info("Received request to fetch soft-deleted users");
        List<UserDto> users = userService.getDeletedUsers();
        log.info("Successfully fetched deleted users. Count: {}", users.size());
        return ResponseEntity.ok(users);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Update user details (Admin only)",
        description = "Updates user fields: firstName, lastName, phoneNumber, status, and assignedHomeSiteId. "
            + "The email and roleName fields are IMMUTABLE after account creation — "
            + "any values sent for email or roleName in the request body are silently ignored."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "User updated successfully",
            content = @Content(schema = @Schema(implementation = UserDto.class))),
        @ApiResponse(responseCode = "400", description = "Validation error in request body", content = @Content),
        @ApiResponse(responseCode = "401", description = "Unauthorized — JWT token missing or invalid", content = @Content),
        @ApiResponse(responseCode = "403", description = "Forbidden — Admin role required", content = @Content),
        @ApiResponse(responseCode = "404", description = "User not found with the given ID", content = @Content)
    })
    public ResponseEntity<UserDto> updateUser(
        @Parameter(description = "Business ID of the user to update", example = "sci_0001", required = true)
        @PathVariable("id") String id,
        @Valid @RequestBody UserUpdateRequest request) {
        log.info("Received request to update user ID: {}", id);
        UserDto updated = userService.updateUser(id, request);
        log.info("Successfully updated user ID: {}", id);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Delete a user account (Admin only)",
        description = "Deletes a user account from the system. If the user is actively referenced by critical records (protocols created, protocols allocated, patients enrolled, samples collected), the deletion will be rejected with a 400 Bad Request."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "User deleted successfully — no content returned"),
        @ApiResponse(responseCode = "400", description = "Validation error — self deletion attempt or user is actively referenced by critical records", content = @Content),
        @ApiResponse(responseCode = "401", description = "Unauthorized — JWT token missing or invalid", content = @Content),
        @ApiResponse(responseCode = "403", description = "Forbidden — Admin role required", content = @Content),
        @ApiResponse(responseCode = "404", description = "User not found", content = @Content)
    })
    public ResponseEntity<Void> deleteUser(
        @Parameter(description = "Business ID of the user to delete", example = "SCI-0001", required = true)
        @PathVariable("id") String id) {
        log.info("Received request to delete user ID: {}", id);
        userService.deleteUser(id);
        log.info("Successfully deleted user ID: {}", id);
        return ResponseEntity.noContent().build();
    }
}
