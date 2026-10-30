package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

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
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SettingDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SettingMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SettingTagMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

/** 设置项仓储实现。 */
@Repository
public class SettingRepositoryImpl extends BaseMybatisPlusRepository<SettingMapper, SettingDO>
        implements
            SettingRepositoryDomainRepository {

    private final SettingTagMapper settingTagMapper;

    public SettingRepositoryImpl(SettingMapper mapper, SettingTagMapper settingTagMapper) {
        super(mapper);
        this.settingTagMapper = settingTagMapper;
    }

    @Override
    public SettingDomainAggregate save(SettingDomainAggregate setting) {
        SettingDO existing = mapper.selectById(setting.getId().getValue());
        SettingDO toSave = toDO(setting);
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
        SettingDO settingDO = mapper.selectById(id.getValue());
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
        LambdaQueryWrapper<SettingDO> wrapper = new LambdaQueryWrapper<SettingDO>().eq(SettingDO::getCode, code)
                .eq(SettingDO::getDeleted, false);
        SettingDO settingDO = mapper.selectOne(wrapper);
        if (settingDO == null) {
            return Optional.empty();
        }
        return Optional.of(toDomain(settingDO));
    }

    @Override
    public boolean existsByCodeExcludeId(String code, String excludeId) {
        LambdaQueryWrapper<SettingDO> wrapper = new LambdaQueryWrapper<SettingDO>().eq(SettingDO::getCode, code)
                .eq(SettingDO::getDeleted, false);
        if (excludeId != null) {
            wrapper.ne(SettingDO::getId, excludeId);
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public List<SettingDomainAggregate> findAll() {
        LambdaQueryWrapper<SettingDO> wrapper = new LambdaQueryWrapper<SettingDO>().eq(SettingDO::getDeleted, false)
                .orderByAsc(SettingDO::getSort).orderByAsc(SettingDO::getCode);
        return mapper.selectList(wrapper).stream().map(this::toDomain).toList();
    }

    @Override
    public List<SettingDomainAggregate> findByTagId(String tagId) {
        List<String> settingIds = settingTagMapper.selectSettingIdsByTagId(tagId);
        if (settingIds.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<SettingDO> wrapper = new LambdaQueryWrapper<SettingDO>().in(SettingDO::getId, settingIds)
                .eq(SettingDO::getDeleted, false).orderByAsc(SettingDO::getSort);
        return mapper.selectList(wrapper).stream().map(this::toDomain).toList();
    }

    @Override
    public void deleteById(SettingIdDomainValueObj id, String operatorId) {
        SettingDO settingDO = mapper.selectById(id.getValue());
        if (settingDO != null) {
            settingDO.setDeleted(true);
            settingDO.setDeletedBy(operatorId);
            settingDO.setDeletedAt(LocalDateTime.now());
            settingDO.setUpdatedAt(LocalDateTime.now());
            mapper.updateById(settingDO);
        }
    }

    private SettingDomainAggregate toDomain(SettingDO settingDO) {
        SettingDomainAggregate setting = new SettingDomainAggregate(new SettingIdDomainValueObj(settingDO.getId()), new SettingCodeDomainValueObj(settingDO.getCode()),
                settingDO.getName(), settingDO.getDescription(), SettingTypeDomainEnum.valueOf(settingDO.getSettingType()),
                settingDO.getOptions(), settingDO.getPlaceholder(), settingDO.isRequired(), settingDO.getSort());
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

    private SettingDO toDO(SettingDomainAggregate setting) {
        SettingDO settingDO = new SettingDO();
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
