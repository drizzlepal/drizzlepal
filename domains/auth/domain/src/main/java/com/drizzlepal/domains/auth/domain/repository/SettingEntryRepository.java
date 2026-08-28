package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.SettingEntry;
import com.drizzlepal.domains.auth.domain.model.enums.SettingScopeType;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;

public interface SettingEntryRepository extends DomainRepository<SettingEntry, String> {

    SettingEntry save(SettingEntry settingEntry);

    Optional<SettingEntry> findSystem(String settingKey);

    Optional<SettingEntry> findByUserId(String settingKey, UserId userId);

    Optional<SettingEntry> findByScope(String settingKey, SettingScopeType scopeType, String scopeId);

    List<SettingEntry> findAllSystem();

    List<SettingEntry> findAllByUserId(UserId userId);

}
