package com.drizzlepal.domains.auth.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.SettingValueDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.SettingScopeTypeDomainEnum;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

/** 设置值仓储接口。 */
public interface SettingValueRepositoryDomainRepository extends DomainRepository {

    /** 保存设置值。 */
    SettingValueDomainAggregate save(SettingValueDomainAggregate settingValue);

    /** 根据设置项 ID 和范围查找。 */
    Optional<SettingValueDomainAggregate> findBySettingIdAndScope(String settingId,
            SettingScopeTypeDomainEnum scopeType, String scopeId);

    /** 查找系统级设置值。 */
    Optional<SettingValueDomainAggregate> findSystemValue(String settingId);

    /** 查找用户级设置值。 */
    Optional<SettingValueDomainAggregate> findUserValue(String settingId, String userId);

    /** 查找所有系统级设置值。 */
    List<SettingValueDomainAggregate> findAllSystemValues();

    /** 查找用户所有设置值。 */
    List<SettingValueDomainAggregate> findAllByUserId(String userId);

    /** 删除设置值（软删除）。 */
    void deleteById(String id, String operatorId);

}
