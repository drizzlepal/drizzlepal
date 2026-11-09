package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.drizzlepal.domains.auth.domain.model.aggregate.SettingDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingCodeDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.SettingRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SettingInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SettingInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SettingTagInfraMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

/** 设置项仓储实现。 */
@Repository
public class SettingInfraRepository extends BaseMybatisPlusRepository<SettingInfraMapper, SettingInfraDataObj>
        implements
            SettingRepositoryDomainRepository,
            InfrastructureRepository {

    /** 设置项标签关系 Mapper。 */
    private final SettingTagInfraMapper settingTagMapper;

    /** 构造设置项仓储实现。 */
    public SettingInfraRepository(SettingInfraMapper mapper, SettingTagInfraMapper settingTagMapper) {
        super(mapper);
        this.settingTagMapper = settingTagMapper;
    }

    @Override
    public SettingDomainAggregate save(SettingDomainAggregate setting) {
        SettingInfraDataObj existing = mapper.selectById(setting.getId().getValue());
        SettingInfraDataObj toSave = toDO(setting);
        if (existing == null) {
            mapper.insert(toSave);
        } else {
            mapper.updateById(toSave);
        }
        // 保存标签关联
        if (!setting.getTagIds().isEmpty()) {
            settingTagMapper.deleteBySettingId(setting.getId().getValue());
            for (String tagId : setting.getTagIds()) {
                settingTagMapper.insert(setting.getId().getValue(), tagId, LocalDateTime.now());
            }
        }
        return setting;
    }

    @Override
    public Optional<SettingDomainAggregate> findById(SettingIdDomainValueObj id) {
        SettingInfraDataObj settingDO = mapper.selectById(id.getValue());
        if (settingDO == null) {
            return Optional.empty();
        }
        return Optional.of(toDomain(settingDO));
    }

    @Override
    public Optional<SettingDomainAggregate> findByCode(SettingCodeDomainValueObj code) {
        return findByCode(code.getValue());
    }

    @Override
    public Optional<SettingDomainAggregate> findByCode(String code) {
        LambdaQueryWrapper<SettingInfraDataObj> wrapper = new LambdaQueryWrapper<SettingInfraDataObj>()
                .eq(SettingInfraDataObj::getCode, code).eq(SettingInfraDataObj::getDeleted, false);
        SettingInfraDataObj settingDO = mapper.selectOne(wrapper);
        if (settingDO == null) {
            return Optional.empty();
        }
        return Optional.of(toDomain(settingDO));
    }

    @Override
    public boolean existsByCodeExcludeId(String code, String excludeId) {
        LambdaQueryWrapper<SettingInfraDataObj> wrapper = new LambdaQueryWrapper<SettingInfraDataObj>()
                .eq(SettingInfraDataObj::getCode, code).eq(SettingInfraDataObj::getDeleted, false);
        if (excludeId != null) {
            wrapper.ne(SettingInfraDataObj::getId, excludeId);
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public List<SettingDomainAggregate> findAll() {
        LambdaQueryWrapper<SettingInfraDataObj> wrapper = new LambdaQueryWrapper<SettingInfraDataObj>()
                .eq(SettingInfraDataObj::getDeleted, false).orderByAsc(SettingInfraDataObj::getSort)
                .orderByAsc(SettingInfraDataObj::getCode);
        return mapper.selectList(wrapper).stream().map(this::toDomain).toList();
    }

    @Override
    public List<SettingDomainAggregate> findByTagId(String tagId) {
        List<String> settingIds = settingTagMapper.selectSettingIdsByTagId(tagId);
        if (settingIds.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<SettingInfraDataObj> wrapper = new LambdaQueryWrapper<SettingInfraDataObj>()
                .in(SettingInfraDataObj::getId, settingIds).eq(SettingInfraDataObj::getDeleted, false)
                .orderByAsc(SettingInfraDataObj::getSort);
        return mapper.selectList(wrapper).stream().map(this::toDomain).toList();
    }

    @Override
    public void deleteById(SettingIdDomainValueObj id, String operatorId) {
        SettingInfraDataObj settingDO = mapper.selectById(id.getValue());
        if (settingDO != null) {
            settingDO.setDeleted(true);
            settingDO.setDeletedBy(operatorId);
            settingDO.setDeletedAt(LocalDateTime.now());
            settingDO.setUpdatedAt(LocalDateTime.now());
            mapper.updateById(settingDO);
        }
    }

    private SettingDomainAggregate toDomain(SettingInfraDataObj settingDO) {
        SettingDomainAggregate setting = new SettingDomainAggregate(new SettingIdDomainValueObj(settingDO.getId()),
                new SettingCodeDomainValueObj(settingDO.getCode()), settingDO.getName(), settingDO.getDescription(),
                SettingTypeDomainEnum.valueOf(settingDO.getSettingType()), settingDO.getOptions(),
                settingDO.getPlaceholder(), settingDO.isRequired(), settingDO.getSort());
        setting.setCreatedBy(settingDO.getCreatedBy());
        setting.setUpdatedBy(settingDO.getUpdatedBy());
        setting.setCreatedAt(settingDO.getCreatedAt());
        setting.setUpdatedAt(settingDO.getUpdatedAt());
        setting.setDeleted(Boolean.TRUE.equals(settingDO.getDeleted()));
        setting.setDeletedBy(settingDO.getDeletedBy());
        setting.setDeletedAt(settingDO.getDeletedAt());
        // 加载标签
        List<String> tagIds = settingTagMapper.selectTagIdsBySettingId(settingDO.getId());
        setting.setTagIds(new ArrayList<>(tagIds));
        return setting;
    }

    private SettingInfraDataObj toDO(SettingDomainAggregate setting) {
        SettingInfraDataObj settingDO = new SettingInfraDataObj();
        settingDO.setId(setting.getId().getValue());
        settingDO.setCode(setting.getCode().getValue());
        settingDO.setName(setting.getName());
        settingDO.setDescription(setting.getDescription());
        settingDO.setSettingType(setting.getSettingType().name());
        settingDO.setOptions(setting.getOptions());
        settingDO.setPlaceholder(setting.getPlaceholder());
        settingDO.setRequired(setting.isRequired());
        settingDO.setSort(setting.getSort());
        settingDO.setCreatedBy(setting.getCreatedBy());
        settingDO.setUpdatedBy(setting.getUpdatedBy());
        settingDO.setCreatedAt(setting.getCreatedAt());
        settingDO.setUpdatedAt(setting.getUpdatedAt());
        settingDO.setDeleted(setting.isDeleted());
        settingDO.setDeletedBy(setting.getDeletedBy());
        settingDO.setDeletedAt(setting.getDeletedAt());
        return settingDO;
    }

}
