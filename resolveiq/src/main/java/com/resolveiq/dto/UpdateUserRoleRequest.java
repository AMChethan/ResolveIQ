package com.resolveiq.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class UpdateUserRoleRequest {

    @NotBlank(message = "Role is required")
    @Pattern(
        regexp = "EMPLOYEE|SUPPORT_ENGINEER|ADMIN",
        message = "Role must be EMPLOYEE, SUPPORT_ENGINEER, or ADMIN"
    )
    private String role;

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}
