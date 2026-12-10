package com.resolveiq.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SystemSettingDto {

    private Long id;
    private String settingKey;

    @NotBlank(message = "Setting value is required")
    @Size(max = 500, message = "Setting value cannot exceed 500 characters")
    private String settingValue;

    private String description;
    private LocalDateTime updatedAt;

    public SystemSettingDto() {
    }

    public SystemSettingDto(Long id, String settingKey, String settingValue,
                            String description, LocalDateTime updatedAt) {
        this.id = id;
        this.settingKey = settingKey;
        this.settingValue = settingValue;
        this.description = description;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public String getSettingKey() { return settingKey; }
    public String getSettingValue() { return settingValue; }
    public void setSettingValue(String settingValue) { this.settingValue = settingValue; }
    public String getDescription() { return description; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
