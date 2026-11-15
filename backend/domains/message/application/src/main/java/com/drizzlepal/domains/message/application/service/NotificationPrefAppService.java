package com.drizzlepal.domains.message.application.service;

import java.util.List;
import java.util.Map;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.message.application.dto.NotificationPrefAppDto;

/** 用户通知偏好应用服务接口。 */
public interface NotificationPrefAppService extends ApplicationService {

    /**
     * 查询用户的所有通知偏好。
     *
     * @param userId 用户 ID
     * @return 偏好映射（类型 -> 是否启用）
     */
    Map<String, Boolean> getPrefs(String userId);

    /**
     * 更新用户的通知偏好。
     *
     * @param userId 用户 ID
     * @param prefs  偏好映射（类型 -> 是否启用）
     */
    void setPrefs(String userId, Map<String, Boolean> prefs);

    /**
     * 将偏好映射转换为 DTO 列表。
     *
     * @param userId 用户 ID
     * @param prefs  偏好映射
     * @return 偏好 DTO 列表
     */
    List<NotificationPrefAppDto> toDtoList(String userId, Map<String, Boolean> prefs);

}
