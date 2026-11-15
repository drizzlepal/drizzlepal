package com.drizzlepal.domains.message.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.message.domain.model.valueobject.NotificationPrefDomainValueObj;

/** 用户通知偏好领域仓储端口。 */
public interface NotificationPrefDomainRepository extends DomainRepository {

    /**
     * 查询用户的所有通知偏好。
     *
     * @param userId 用户 ID
     * @return 偏好列表
     */
    List<NotificationPrefDomainValueObj> findByUserId(String userId);

    /**
     * 按用户和类型查询单个偏好。
     *
     * @param userId   用户 ID
     * @param prefType 偏好类型
     * @return 偏好对象，不存在时返回空
     */
    Optional<NotificationPrefDomainValueObj> findByUserIdAndType(String userId, String prefType);

    /**
     * 保存或更新偏好。
     *
     * @param dataObject 偏好领域对象
     */
    void saveOrUpdate(NotificationPrefDomainValueObj dataObject);

}
