package com.drizzlepal.domains.auth.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.Setting;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingCode;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingId;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

/** 设置项仓储接口。 */
public interface SettingRepository extends DomainRepository<Setting, String> {

    /** 保存设置项。 */
    Setting save(Setting setting);

    /** 根据 ID 查找。 */
    Optional<Setting> findById(SettingId id);

    /** 根据编码查找。 */
    Optional<Setting> findByCode(SettingCode code);

    /** 根据编码查找（字符串参数）。 */
    Optional<Setting> findByCode(String code);

    /** 检查编码是否已存在（排除指定 ID）。 */
    boolean existsByCodeExcludeId(String code, String excludeId);

    /** 查询所有设置项（按 sort 排序）。 */
    List<Setting> findAll();

    /** 根据标签 ID 查询设置项。 */
    List<Setting> findByTagId(String tagId);

    /** 删除设置项（软删除）。 */
    void deleteById(SettingId id, String operatorId);

}
