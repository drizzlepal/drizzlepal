package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.auth.domain.model.aggregate.SystemBackupDomainAggregate;
import com.drizzlepal.domains.auth.domain.repository.SystemBackupRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SystemBackupDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SystemBackupMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

/** 系统备份仓储实现（审计操作人统一取令牌上下文中的 userId）。 */
@Repository
public class SystemBackupRepositoryImpl extends BaseMybatisPlusRepository<SystemBackupMapper, SystemBackupDO>
        implements
            SystemBackupRepositoryDomainRepository {

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造系统备份仓储。
     *
     * @param mapper
     *        系统备份 Mapper
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public SystemBackupRepositoryImpl(SystemBackupMapper mapper, TokenContextProvider tokenContextProvider) {
        super(mapper);
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public SystemBackupDomainAggregate save(SystemBackupDomainAggregate backup) {
        SystemBackupDO dataObject = toDO(backup);
        saveOrUpdate(dataObject);
        backup.setCreatedBy(dataObject.getCreatedBy());
        backup.setUpdatedBy(dataObject.getUpdatedBy());
        backup.setCreatedAt(dataObject.getCreatedAt());
        backup.setUpdatedAt(dataObject.getUpdatedAt());
        backup.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        return backup;
    }

    @Override
    public Optional<SystemBackupDomainAggregate> findById(String id) {
        return findActiveById(id).map(this::toDomain);
    }

    @Override
    public List<SystemBackupDomainAggregate> findRecent(int limit) {
        LambdaQueryWrapper<SystemBackupDO> wrapper = new LambdaQueryWrapper<SystemBackupDO>()
                .eq(SystemBackupDO::getDeleted, false).orderByDesc(SystemBackupDO::getCreatedAt);
        Page<SystemBackupDO> page = new Page<>(1, Math.max(limit, 1));
        return mapper.selectPage(page, wrapper).getRecords().stream().map(this::toDomain).toList();
    }

    @Override
    public void deleteById(String id, String operatorId) {
        findById(id).ifPresent(backup -> {
            backup.markDeleted(operatorId);
            SystemBackupDO dataObject = new SystemBackupDO();
            dataObject.setId(backup.getId());
            dataObject.setDeletedBy(backup.getDeletedBy());
            dataObject.setDeletedAt(backup.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    @Override
    protected void beforeCreate(SystemBackupDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(SystemBackupDO existed, SystemBackupDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

    private SystemBackupDomainAggregate toDomain(SystemBackupDO dataObject) {
        SystemBackupDomainAggregate backup = new SystemBackupDomainAggregate(dataObject.getId(), dataObject.getObjectKey(),
                dataObject.getFileName(), dataObject.getFileSize(), dataObject.getTableCount(),
                dataObject.getRowCount(), dataObject.getObjectCount(), dataObject.getObjectBytes());
        backup.setCreatedBy(dataObject.getCreatedBy());
        backup.setUpdatedBy(dataObject.getUpdatedBy());
        backup.setCreatedAt(dataObject.getCreatedAt());
        backup.setUpdatedAt(dataObject.getUpdatedAt());
        backup.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        backup.setDeletedBy(dataObject.getDeletedBy());
        backup.setDeletedAt(dataObject.getDeletedAt());
        return backup;
    }

    private SystemBackupDO toDO(SystemBackupDomainAggregate backup) {
        SystemBackupDO dataObject = new SystemBackupDO();
        dataObject.setId(backup.getId());
        dataObject.setObjectKey(backup.getObjectKey());
        dataObject.setFileName(backup.getFileName());
        dataObject.setFileSize(backup.getFileSize());
        dataObject.setTableCount(backup.getTableCount());
        dataObject.setRowCount(backup.getRowCount());
        dataObject.setObjectCount(backup.getObjectCount());
        dataObject.setObjectBytes(backup.getObjectBytes());
        dataObject.setDeleted(backup.isDeleted());
        dataObject.setCreatedBy(backup.getCreatedBy());
        dataObject.setUpdatedBy(backup.getUpdatedBy());
        dataObject.setCreatedAt(backup.getCreatedAt());
        dataObject.setUpdatedAt(backup.getUpdatedAt());
        dataObject.setDeletedBy(backup.getDeletedBy());
        dataObject.setDeletedAt(backup.getDeletedAt());
        return dataObject;
    }

}
