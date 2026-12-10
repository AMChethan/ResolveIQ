package com.resolveiq.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.resolveiq.dto.AdminCreateUserRequest;
import com.resolveiq.dto.UpdateUserRoleRequest;
import com.resolveiq.dto.UpdateUserStatusRequest;
import com.resolveiq.dto.UserRegistrationRequest;
import com.resolveiq.dto.UserResponse;
import com.resolveiq.entity.User;
import com.resolveiq.service.UserService;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // Public self-registration (always EMPLOYEE)
    @PostMapping("/register")
    public ResponseEntity<UserResponse> registerUser(
            @Valid @RequestBody UserRegistrationRequest request) {

        UserResponse response = userService.registerUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Admin: list all users
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    // Admin: list active support engineers for assignment
    @GetMapping("/support-engineers")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserResponse>> getSupportEngineers() {
        return ResponseEntity.ok(userService.getSupportEngineers());
    }

    // Admin: create user with explicit role
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> createUserByAdmin(
            @Valid @RequestBody AdminCreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userService.createUserByAdmin(request));
    }

    // Admin: update user role
    @PatchMapping("/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> updateUserRole(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRoleRequest request,
            Authentication authentication) {
        User actor = userService.getUserByEmailOrThrow(authentication.getName());
        return ResponseEntity.ok(userService.updateUserRole(id, request.getRole(), actor));
    }

    // Admin: activate/deactivate user
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> updateUserStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserStatusRequest request,
            Authentication authentication) {
        User actor = userService.getUserByEmailOrThrow(authentication.getName());
        return ResponseEntity.ok(userService.updateUserStatus(id, request.getActive(), actor));
    }
}
