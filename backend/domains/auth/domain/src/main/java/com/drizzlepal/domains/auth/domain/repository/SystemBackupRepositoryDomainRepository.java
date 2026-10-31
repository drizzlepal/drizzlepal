package com.drizzlepal.domains.auth.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.SystemBackupDomainAggregate;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

/** 系统备份仓储接口。 */
public interface SystemBackupRepositoryDomainRepository extends DomainRepository {

    /**
     * 保存备份记录（按主键 upsert）。
     *
     * @param backup
     *        备份聚合根
     * @return 保存后的备份聚合根
     */
    SystemBackupDomainAggregate save(SystemBackupDomainAggregate backup);

    /**
     * 按 ID 查找未软删除的备份记录。
     *
     * @param id
     *        备份ID
     * @return 备份聚合根；不存在或已软删除返回 empty
     */
    Optional<SystemBackupDomainAggregate> findById(String id);

    /**
     * 查询最近的备份记录（按 created_at 倒序）。
     *
     * @param limit
     *        最大返回条数
     * @return 备份聚合根列表
     */
    List<SystemBackupDomainAggregate> findRecent(int limit);

    /**
     * 软删除备份记录。
     *
     * @param id
     *        备份ID
     * @param operatorId
     *        操作人ID
     */
    void deleteById(String id, String operatorId);

}
