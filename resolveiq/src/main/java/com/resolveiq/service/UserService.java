package com.resolveiq.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.resolveiq.dto.AdminCreateUserRequest;
import com.resolveiq.dto.UserRegistrationRequest;
import com.resolveiq.dto.UserResponse;
import com.resolveiq.entity.User;
import com.resolveiq.exception.ResourceNotFoundException;
import com.resolveiq.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse registerUser(UserRegistrationRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new IllegalArgumentException(
                    "Email is already registered");
        }

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPassword(
                passwordEncoder.encode(request.getPassword()));
        // Public registration can only create EMPLOYEE accounts.
        user.setRole("EMPLOYEE");
        user.setActive(true);

        User savedUser = userRepository.save(user);

        return convertToResponse(savedUser);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getSupportEngineers() {
        return userRepository.findByRoleAndActiveTrueOrderByFullNameAsc("SUPPORT_ENGINEER")
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    @Transactional
    public UserResponse createUserByAdmin(AdminCreateUserRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new IllegalArgumentException(
                    "Email is already registered");
        }

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(request.getRole());
        user.setActive(true);

        return convertToResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateUserRole(Long userId, String role, User actor) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        if (target.getId().equals(actor.getId()) && !"ADMIN".equals(role)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Administrators cannot remove their own ADMIN role");
        }

        target.setRole(role);
        return convertToResponse(userRepository.save(target));
    }

    @Transactional
    public UserResponse updateUserStatus(Long userId, boolean active, User actor) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        if (target.getId().equals(actor.getId()) && !active) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Administrators cannot deactivate their own account");
        }

        target.setActive(active);
        return convertToResponse(userRepository.save(target));
    }

    @Transactional(readOnly = true)
    public User getUserByEmailOrThrow(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found"));
    }

    private UserResponse convertToResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.isActive(),
                user.getCreatedAt()
        );
    }
}
