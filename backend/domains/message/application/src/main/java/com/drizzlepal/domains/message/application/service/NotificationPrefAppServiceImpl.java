package com.drizzlepal.domains.message.application.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import com.drizzlepal.domains.message.application.dto.NotificationPrefAppDto;
import com.drizzlepal.domains.message.domain.model.valueobject.NotificationPrefDomainValueObj;
import com.drizzlepal.domains.message.domain.repository.NotificationPrefDomainRepository;

/** 用户通知偏好应用服务实现。 */
public class NotificationPrefAppServiceImpl implements NotificationPrefAppService {

    /** 预定义的通知偏好类型及默认值。 */
    private static final Map<String, Boolean> DEFAULT_PREFS = new LinkedHashMap<>();

    static {
        DEFAULT_PREFS.put("system", true);
        DEFAULT_PREFS.put("notice", true);
        DEFAULT_PREFS.put("mention", true);
        DEFAULT_PREFS.put("like", true);
        DEFAULT_PREFS.put("comment_reply", true);
    }

    /** 通知偏好仓储。 */
    private final NotificationPrefDomainRepository prefRepository;

    /**
     * 构造用户通知偏好应用服务实现。
     *
     * @param prefRepository 通知偏好仓储
     */
    public NotificationPrefAppServiceImpl(NotificationPrefDomainRepository prefRepository) {
        this.prefRepository = prefRepository;
    }

    @Override
    public Map<String, Boolean> getPrefs(String userId) {
        List<NotificationPrefDomainValueObj> list =
                prefRepository.findByUserId(userId);
        Map<String, Boolean> result = new LinkedHashMap<>(DEFAULT_PREFS);
        for (NotificationPrefDomainValueObj obj : list) {
            result.put(obj.getPrefType(), obj.getEnabled());
        }
        return result;
    }

    @Override
    public void setPrefs(String userId, Map<String, Boolean> prefs) {
        if (prefs == null || prefs.isEmpty()) {
            return;
        }
        for (Map.Entry<String, Boolean> entry : prefs.entrySet()) {
            NotificationPrefDomainValueObj existed =
                    prefRepository.findByUserIdAndType(userId, entry.getKey()).orElse(null);
            NotificationPrefDomainValueObj dataObject =
                    new NotificationPrefDomainValueObj(
                            existed != null ? existed.getId() : UUID.randomUUID().toString(),
                            userId, entry.getKey(), entry.getValue());
            prefRepository.saveOrUpdate(dataObject);
        }
    }

    @Override
    public List<NotificationPrefAppDto> toDtoList(String userId, Map<String, Boolean> prefs) {
        return prefs.entrySet().stream()
                .map(entry -> new NotificationPrefAppDto(userId, entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());
    }

}
