package com.drizzlepal.domains.auth.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.SettingValue;
import com.drizzlepal.domains.auth.domain.model.enums.SettingScopeType;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

/** 设置值仓储接口。 */
public interface SettingValueRepository extends DomainRepository<SettingValue, String> {

    /** 保存设置值。 */
    SettingValue save(SettingValue settingValue);

    /** 根据设置项 ID 和范围查找。 */
    Optional<SettingValue> findBySettingIdAndScope(String settingId, SettingScopeType scopeType, String scopeId);

    /** 查找系统级设置值。 */
    Optional<SettingValue> findSystemValue(String settingId);

    /** 查找用户级设置值。 */
    Optional<SettingValue> findUserValue(String settingId, String userId);

    /** 查找所有系统级设置值。 */
    List<SettingValue> findAllSystemValues();

    /** 查找用户所有设置值。 */
    List<SettingValue> findAllByUserId(String userId);

    /** 删除设置值（软删除）。 */
    void deleteById(String id, String operatorId);

}
