package com.resolveiq.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.resolveiq.entity.SystemSetting;

public interface SystemSettingRepository extends JpaRepository<SystemSetting, Long> {

    Optional<SystemSetting> findBySettingKey(String settingKey);
}
