package com.drizzlepal.domains.auth.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.SettingDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingCodeDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingIdDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

/** 设置项仓储接口。 */
public interface SettingRepositoryDomainRepository extends DomainRepository {

    /** 保存设置项。 */
    SettingDomainAggregate save(SettingDomainAggregate setting);

    /** 根据 ID 查找。 */
    Optional<SettingDomainAggregate> findById(SettingIdDomainValueObj id);

    /** 根据编码查找。 */
    Optional<SettingDomainAggregate> findByCode(SettingCodeDomainValueObj code);

    /** 根据编码查找（字符串参数）。 */
    Optional<SettingDomainAggregate> findByCode(String code);

    /** 检查编码是否已存在（排除指定 ID）。 */
    boolean existsByCodeExcludeId(String code, String excludeId);

    /** 查询所有设置项（按 sort 排序）。 */
    List<SettingDomainAggregate> findAll();

    /** 根据标签 ID 查询设置项。 */
    List<SettingDomainAggregate> findByTagId(String tagId);

    /** 删除设置项（软删除）。 */
    void deleteById(SettingIdDomainValueObj id, String operatorId);

}
