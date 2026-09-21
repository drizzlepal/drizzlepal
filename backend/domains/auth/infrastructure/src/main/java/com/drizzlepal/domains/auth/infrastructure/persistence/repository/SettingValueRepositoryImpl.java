package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.drizzlepal.domains.auth.domain.model.aggregate.SettingValue;
import com.drizzlepal.domains.auth.domain.model.enums.SettingScopeType;
import com.drizzlepal.domains.auth.domain.repository.SettingValueRepository;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SettingValueDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SettingValueMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

/** 设置值仓储实现。 */
@Repository
public class SettingValueRepositoryImpl extends BaseMybatisPlusRepository<SettingValueMapper, SettingValueDO>
        implements
            SettingValueRepository {

    public SettingValueRepositoryImpl(SettingValueMapper mapper) {
        super(mapper);
    }

    @Override
    public SettingValue save(SettingValue settingValue) {
        SettingValueDO existing = mapper.selectById(settingValue.getId());
        SettingValueDO toSave = toDO(settingValue);
        if (existing == null) {
            mapper.insert(toSave);
        } else {
            mapper.updateById(toSave);
        }
        return settingValue;
    }

    @Override
    public Optional<SettingValue> findBySettingIdAndScope(String settingId, SettingScopeType scopeType,
            String scopeId) {
        SettingValueDO settingValueDO = mapper.selectBySettingIdAndScope(settingId, scopeType.name(), scopeId);
        if (settingValueDO == null) {
            return Optional.empty();
        }
        return Optional.of(toDomain(settingValueDO));
    }

    @Override
    public Optional<SettingValue> findSystemValue(String settingId) {
        SettingValueDO settingValueDO = mapper.selectSystemValue(settingId);
        if (settingValueDO == null) {
            return Optional.empty();
        }
        return Optional.of(toDomain(settingValueDO));
    }

    @Override
    public Optional<SettingValue> findUserValue(String settingId, String userId) {
        SettingValueDO settingValueDO = mapper.selectUserValue(settingId, userId);
        if (settingValueDO == null) {
            return Optional.empty();
        }
        return Optional.of(toDomain(settingValueDO));
    }

    @Override
    public List<SettingValue> findAllSystemValues() {
        return mapper.selectAllSystemValues().stream().map(this::toDomain).toList();
    }

    @Override
    public List<SettingValue> findAllByUserId(String userId) {
        return mapper.selectAllByUserId(userId).stream().map(this::toDomain).toList();
    }

    @Override
    public void deleteById(String id, String operatorId) {
        SettingValueDO settingValueDO = mapper.selectById(id);
        if (settingValueDO != null) {
            settingValueDO.setDeleted(true);
            settingValueDO.setDeletedBy(operatorId);
            settingValueDO.setDeletedAt(LocalDateTime.now());
            settingValueDO.setUpdatedAt(LocalDateTime.now());
            mapper.updateById(settingValueDO);
        }
    }

    private SettingValue toDomain(SettingValueDO settingValueDO) {
        SettingValue settingValue = new SettingValue(settingValueDO.getId(), settingValueDO.getSettingId(),
                SettingScopeType.valueOf(settingValueDO.getScopeType()), settingValueDO.getScopeId(),
                settingValueDO.getValue());
        settingValue.setCreatedBy(settingValueDO.getCreatedBy());
        settingValue.setUpdatedBy(settingValueDO.getUpdatedBy());
        settingValue.setCreatedAt(settingValueDO.getCreatedAt());
        settingValue.setUpdatedAt(settingValueDO.getUpdatedAt());
        settingValue.setDeleted(Boolean.TRUE.equals(settingValueDO.getDeleted()));
        settingValue.setDeletedBy(settingValueDO.getDeletedBy());
        settingValue.setDeletedAt(settingValueDO.getDeletedAt());
        return settingValue;
    }

    private SettingValueDO toDO(SettingValue settingValue) {
        SettingValueDO settingValueDO = new SettingValueDO();
        settingValueDO.setId(settingValue.getId());
        settingValueDO.setSettingId(settingValue.getSettingId());
        settingValueDO.setScopeType(settingValue.getScopeType().name());
        settingValueDO.setScopeId(settingValue.getScopeId());
        settingValueDO.setValue(settingValue.getValue());
        settingValueDO.setCreatedBy(settingValue.getCreatedBy());
        settingValueDO.setUpdatedBy(settingValue.getUpdatedBy());
        settingValueDO.setCreatedAt(settingValue.getCreatedAt());
        settingValueDO.setUpdatedAt(settingValue.getUpdatedAt());
        settingValueDO.setDeleted(settingValue.isDeleted());
        settingValueDO.setDeletedBy(settingValue.getDeletedBy());
        settingValueDO.setDeletedAt(settingValue.getDeletedAt());
        return settingValueDO;
    }

}
