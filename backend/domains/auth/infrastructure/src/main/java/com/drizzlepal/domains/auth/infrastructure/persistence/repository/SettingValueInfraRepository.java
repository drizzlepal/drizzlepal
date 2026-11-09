package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.drizzlepal.domains.auth.domain.model.aggregate.SettingValueDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.SettingScopeTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.repository.SettingValueRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SettingValueInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SettingValueInfraMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

/** 设置值仓储实现。 */
@Repository
public class SettingValueInfraRepository
        extends
            BaseMybatisPlusRepository<SettingValueInfraMapper, SettingValueInfraDataObj>
        implements
            SettingValueRepositoryDomainRepository,
            InfrastructureRepository {

    /** 构造设置值仓储实现。 */
    public SettingValueInfraRepository(SettingValueInfraMapper mapper) {
        super(mapper);
    }

    @Override
    public SettingValueDomainAggregate save(SettingValueDomainAggregate settingValue) {
        SettingValueInfraDataObj existing = mapper.selectById(settingValue.getId());
        SettingValueInfraDataObj toSave = toDO(settingValue);
        if (existing == null) {
            mapper.insert(toSave);
        } else {
            mapper.updateById(toSave);
        }
        return settingValue;
    }

    @Override
    public Optional<SettingValueDomainAggregate> findBySettingIdAndScope(String settingId,
            SettingScopeTypeDomainEnum scopeType, String scopeId) {
        SettingValueInfraDataObj settingValueDO = mapper.selectBySettingIdAndScope(settingId, scopeType.name(),
                scopeId);
        if (settingValueDO == null) {
            return Optional.empty();
        }
        return Optional.of(toDomain(settingValueDO));
    }

    @Override
    public Optional<SettingValueDomainAggregate> findSystemValue(String settingId) {
        SettingValueInfraDataObj settingValueDO = mapper.selectSystemValue(settingId);
        if (settingValueDO == null) {
            return Optional.empty();
        }
        return Optional.of(toDomain(settingValueDO));
    }

    @Override
    public Optional<SettingValueDomainAggregate> findUserValue(String settingId, String userId) {
        SettingValueInfraDataObj settingValueDO = mapper.selectUserValue(settingId, userId);
        if (settingValueDO == null) {
            return Optional.empty();
        }
        return Optional.of(toDomain(settingValueDO));
    }

    @Override
    public List<SettingValueDomainAggregate> findAllSystemValues() {
        return mapper.selectAllSystemValues().stream().map(this::toDomain).toList();
    }

    @Override
    public List<SettingValueDomainAggregate> findAllByUserId(String userId) {
        return mapper.selectAllByUserId(userId).stream().map(this::toDomain).toList();
    }

    @Override
    public void deleteById(String id, String operatorId) {
        SettingValueInfraDataObj settingValueDO = mapper.selectById(id);
        if (settingValueDO != null) {
            settingValueDO.setDeleted(true);
            settingValueDO.setDeletedBy(operatorId);
            settingValueDO.setDeletedAt(LocalDateTime.now());
            settingValueDO.setUpdatedAt(LocalDateTime.now());
            mapper.updateById(settingValueDO);
        }
    }

    private SettingValueDomainAggregate toDomain(SettingValueInfraDataObj settingValueDO) {
        SettingValueDomainAggregate settingValue = new SettingValueDomainAggregate(settingValueDO.getId(),
                settingValueDO.getSettingId(), SettingScopeTypeDomainEnum.valueOf(settingValueDO.getScopeType()),
                settingValueDO.getScopeId(), settingValueDO.getValue());
        settingValue.setCreatedBy(settingValueDO.getCreatedBy());
        settingValue.setUpdatedBy(settingValueDO.getUpdatedBy());
        settingValue.setCreatedAt(settingValueDO.getCreatedAt());
        settingValue.setUpdatedAt(settingValueDO.getUpdatedAt());
        settingValue.setDeleted(Boolean.TRUE.equals(settingValueDO.getDeleted()));
        settingValue.setDeletedBy(settingValueDO.getDeletedBy());
        settingValue.setDeletedAt(settingValueDO.getDeletedAt());
        return settingValue;
    }

    private SettingValueInfraDataObj toDO(SettingValueDomainAggregate settingValue) {
        SettingValueInfraDataObj settingValueDO = new SettingValueInfraDataObj();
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
