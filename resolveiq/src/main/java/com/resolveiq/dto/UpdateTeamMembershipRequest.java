package com.resolveiq.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public class UpdateTeamMembershipRequest {

    @Size(max = 500, message = "Skills cannot exceed 500 characters")
    private String skills;

    @Min(value = 1, message = "Max workload must be at least 1")
    @Max(value = 100, message = "Max workload cannot exceed 100")
    private Integer maxWorkload;

    public String getSkills() {
        return skills;
    }

    public void setSkills(String skills) {
        this.skills = skills;
    }

    public Integer getMaxWorkload() {
        return maxWorkload;
    }

    public void setMaxWorkload(Integer maxWorkload) {
        this.maxWorkload = maxWorkload;
    }
}
