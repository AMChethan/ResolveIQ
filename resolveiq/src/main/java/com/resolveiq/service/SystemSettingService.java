package com.resolveiq.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.resolveiq.dto.SystemSettingDto;
import com.resolveiq.entity.SystemSetting;
import com.resolveiq.exception.ResourceNotFoundException;
import com.resolveiq.repository.SystemSettingRepository;

@Service
public class SystemSettingService {

    private final SystemSettingRepository settingRepository;

    public SystemSettingService(SystemSettingRepository settingRepository) {
        this.settingRepository = settingRepository;
    }

    @Transactional(readOnly = true)
    public List<SystemSettingDto> getAllSettings() {
        return settingRepository.findAll(Sort.by(Sort.Direction.ASC, "settingKey"))
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public String getValue(String key, String defaultValue) {
        return settingRepository.findBySettingKey(key)
                .map(SystemSetting::getSettingValue)
                .orElse(defaultValue);
    }

    @Transactional(readOnly = true)
    public boolean getBooleanValue(String key, boolean defaultValue) {
        return settingRepository.findBySettingKey(key)
                .map(s -> Boolean.parseBoolean(s.getSettingValue()))
                .orElse(defaultValue);
    }

    @Transactional
    public SystemSettingDto updateSetting(String key, String value, String description) {
        SystemSetting setting = settingRepository.findBySettingKey(key)
                .orElseGet(() -> {
                    SystemSetting created = new SystemSetting();
                    created.setSettingKey(key);
                    return created;
                });

        setting.setSettingValue(value.trim());
        if (description != null && !description.isBlank()) {
            setting.setDescription(description.trim());
        }
        return toDto(settingRepository.save(setting));
    }

    @Transactional
    public SystemSettingDto updateExistingSetting(String key, String value) {
        SystemSetting setting = settingRepository.findBySettingKey(key)
                .orElseThrow(() -> new ResourceNotFoundException("System setting not found: " + key));
        setting.setSettingValue(value.trim());
        return toDto(settingRepository.save(setting));
    }

    private SystemSettingDto toDto(SystemSetting setting) {
        return new SystemSettingDto(
                setting.getId(),
                setting.getSettingKey(),
                setting.getSettingValue(),
                setting.getDescription(),
                setting.getUpdatedAt()
        );
    }
}
