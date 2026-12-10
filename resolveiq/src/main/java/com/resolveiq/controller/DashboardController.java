package com.resolveiq.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.resolveiq.dto.DashboardMetricsResponse;
import com.resolveiq.entity.User;
import com.resolveiq.service.DashboardService;
import com.resolveiq.service.UserService;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;
    private final UserService userService;

    public DashboardController(
            DashboardService dashboardService,
            UserService userService) {
        this.dashboardService = dashboardService;
        this.userService = userService;
    }

    @GetMapping
    public ResponseEntity<DashboardMetricsResponse> getDashboard(Authentication authentication) {
        User user = userService.getUserByEmailOrThrow(authentication.getName());
        return ResponseEntity.ok(dashboardService.getDashboardForUser(user));
    }

    @GetMapping("/employee")
    public ResponseEntity<DashboardMetricsResponse> getEmployeeDashboard(Authentication authentication) {
        User user = userService.getUserByEmailOrThrow(authentication.getName());
        return ResponseEntity.ok(dashboardService.getEmployeeDashboard(user));
    }

    @GetMapping("/engineer")
    @PreAuthorize("hasAnyRole('SUPPORT_ENGINEER', 'ADMIN')")
    public ResponseEntity<DashboardMetricsResponse> getEngineerDashboard(Authentication authentication) {
        User user = userService.getUserByEmailOrThrow(authentication.getName());
        return ResponseEntity.ok(dashboardService.getEngineerDashboard(user));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DashboardMetricsResponse> getAdminDashboard() {
        return ResponseEntity.ok(dashboardService.getAdminDashboard());
    }
}
