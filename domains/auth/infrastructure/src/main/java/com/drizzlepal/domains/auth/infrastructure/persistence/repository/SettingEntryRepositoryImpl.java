package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.auth.domain.model.aggregate.SettingEntry;
import com.drizzlepal.domains.auth.domain.model.enums.SettingScopeType;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.domain.repository.SettingEntryRepository;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SettingEntryDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SettingEntryMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class SettingEntryRepositoryImpl extends BaseMybatisPlusRepository<SettingEntryMapper, SettingEntryDO>
        implements
            SettingEntryRepository {

    private final TokenContextProvider tokenContextProvider;

    public SettingEntryRepositoryImpl(SettingEntryMapper mapper, TokenContextProvider tokenContextProvider) {
        super(mapper);
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public SettingEntry save(SettingEntry settingEntry) {
        String scopeId = settingEntry.getScopeId();
        SettingEntryDO entry = new SettingEntryDO();
        entry.setId(buildId(settingEntry.getSettingKey(), settingEntry.getScopeType(), scopeId));
        entry.setSettingKey(settingEntry.getSettingKey());
        entry.setScopeType(settingEntry.getScopeType().name());
        entry.setScopeId(scopeId);
        entry.setValue(settingEntry.getValueJson());
        saveOrUpdate(entry);
        settingEntry.setCreatedAt(entry.getCreatedAt());
        settingEntry.setUpdatedAt(entry.getUpdatedAt());
        settingEntry.setCreatedBy(entry.getCreatedBy());
        settingEntry.setUpdatedBy(entry.getUpdatedBy());
        return settingEntry;
    }

    @Override
    public Optional<SettingEntry> findSystem(String settingKey) {
        return findByScope(settingKey, SettingScopeType.SYSTEM, null);
    }

    @Override
    public Optional<SettingEntry> findByUserId(String settingKey, UserId userId) {
        return findByScope(settingKey, SettingScopeType.USER, userId.getValue());
    }

    @Override
    public Optional<SettingEntry> findByScope(String settingKey, SettingScopeType scopeType, String scopeId) {
        SettingEntryDO entry = mapper.selectActiveByScope(settingKey, scopeType.name(), scopeId);
        if (entry == null) {
            return Optional.empty();
        }
        return Optional.of(toDomain(entry, scopeType, scopeId));
    }

    @Override
    public List<SettingEntry> findAllSystem() {
        return mapper.selectAllActiveByScope(SettingScopeType.SYSTEM.name(), null).stream()
                .map(entry -> toDomain(entry, SettingScopeType.SYSTEM, null)).toList();
    }

    @Override
    public List<SettingEntry> findAllByUserId(UserId userId) {
        return mapper.selectAllActiveByScope(SettingScopeType.USER.name(), userId.getValue()).stream()
                .map(entry -> toDomain(entry, SettingScopeType.USER, userId.getValue())).toList();
    }

    @Override
    protected void beforeCreate(SettingEntryDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(SettingEntryDO existed, SettingEntryDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

    private static String buildId(String settingKey, SettingScopeType scopeType, String scopeId) {
        return scopeType == SettingScopeType.SYSTEM
                ? "setting:system:" + settingKey
                : "setting:user:" + scopeId + ":" + settingKey;
    }

    private static SettingEntry toDomain(SettingEntryDO entry, SettingScopeType scopeType, String scopeId) {
        SettingEntry settingEntry = new SettingEntry(entry.getSettingKey(), scopeType, scopeId, entry.getValue());
        settingEntry.setCreatedAt(entry.getCreatedAt());
        settingEntry.setUpdatedAt(entry.getUpdatedAt());
        settingEntry.setCreatedBy(entry.getCreatedBy());
        settingEntry.setUpdatedBy(entry.getUpdatedBy());
        settingEntry.setDeleted(Boolean.TRUE.equals(entry.getDeleted()));
        settingEntry.setDeletedAt(entry.getDeletedAt());
        settingEntry.setDeletedBy(entry.getDeletedBy());
        return settingEntry;
    }

}
