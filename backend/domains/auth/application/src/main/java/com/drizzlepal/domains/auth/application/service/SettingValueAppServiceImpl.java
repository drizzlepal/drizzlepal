package com.drizzlepal.domains.auth.application.service;

import java.util.LinkedHashMap;
import java.util.Map;

import com.drizzlepal.domains.auth.application.dto.EffectiveSettingAppDto;
import com.drizzlepal.domains.auth.application.dto.EffectiveSettingsAppDto;
import com.drizzlepal.domains.auth.application.dto.SettingAppDto;
import com.drizzlepal.domains.auth.domain.exception.SettingNotFoundExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.aggregate.SettingDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.aggregate.SettingValueDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.SettingScopeTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.repository.SettingRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.SettingValueRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 设置值服务实现。 */
public class SettingValueAppServiceImpl implements SettingValueAppService, ApplicationService {

    /**
     * 设置仓储
     */
    private final SettingRepositoryDomainRepository settingRepository;

    /**
     * 设置值仓储
     */
    private final SettingValueRepositoryDomainRepository settingValueRepository;

    /**
     * 领域日志
     */
    private final DomainLogger domainLogger;

    /**
     * JSON对象映射器
     */
    private final ObjectMapper objectMapper;

    /**
     * 构造设置值服务。
     *
     * @param settingRepository      设置仓储
     * @param settingValueRepository 设置值仓储
     * @param domainLogger           领域日志
     * @param objectMapper           JSON对象映射器
     */
    public SettingValueAppServiceImpl(SettingRepositoryDomainRepository settingRepository,
            SettingValueRepositoryDomainRepository settingValueRepository, DomainLogger domainLogger,
            ObjectMapper objectMapper) {
        this.settingRepository = settingRepository;
        this.settingValueRepository = settingValueRepository;
        this.domainLogger = domainLogger;
        this.objectMapper = objectMapper;
    }

    @Override
    public SettingAppDto getUserSetting(String code, String userId) {
        SettingDomainAggregate setting = settingRepository.findByCode(code)
                .orElseThrow(() -> new SettingNotFoundExceptionDomainException(code));
        SettingValueDomainAggregate value = settingValueRepository.findUserValue(setting.getId().getValue(), userId)
                .orElseGet(() -> null);
        return toResult(setting, value);
    }

    @Override
    public SettingAppDto updateUserSetting(String code, String valueJson, String userId) {
        long start = System.currentTimeMillis();
        SettingDomainAggregate setting = settingRepository.findByCode(code)
                .orElseThrow(() -> new SettingNotFoundExceptionDomainException(code));
        validateJson(valueJson);
        boolean isNew = settingValueRepository.findUserValue(setting.getId().getValue(), userId).isEmpty();
        SettingValueDomainAggregate value = settingValueRepository.findUserValue(setting.getId().getValue(), userId)
                .orElseGet(() -> new SettingValueDomainAggregate(java.util.UUID.randomUUID().toString(),
                        setting.getId().getValue(), SettingScopeTypeDomainEnum.USER, userId, valueJson));
        value.setValue(valueJson);
        if (isNew) {
            value.markCreated(userId);
        }
        value.markUpdated(userId);
        settingValueRepository.save(value);
        domainLogger.trace(System.currentTimeMillis() - start, "更新用户设置", Map.of("userId", userId, "code", code));
        return toResult(setting, value);
    }

    @Override
    public EffectiveSettingAppDto getEffectiveSetting(String code, String userId) {
        SettingDomainAggregate setting = settingRepository.findByCode(code)
                .orElseThrow(() -> new SettingNotFoundExceptionDomainException(code));
        String settingId = setting.getId().getValue();
        SettingValueDomainAggregate systemValue = settingValueRepository.findSystemValue(settingId)
                .orElseGet(() -> null);
        if (userId == null || userId.isBlank()) {
            return new EffectiveSettingAppDto(code, systemValue == null ? null : systemValue.getValue());
        }
        SettingValueDomainAggregate userValue = settingValueRepository.findUserValue(settingId, userId)
                .orElseGet(() -> null);
        String merged = mergeJson(systemValue == null ? null : systemValue.getValue(),
                userValue == null ? null : userValue.getValue());
        return new EffectiveSettingAppDto(code, merged);
    }

    @Override
    public EffectiveSettingsAppDto getEffectiveSettings(String userId) {
        Map<String, String> merged = new LinkedHashMap<>();
        for (SettingDomainAggregate setting : settingRepository.findAll()) {
            String settingId = setting.getId().getValue();
            SettingValueDomainAggregate systemValue = settingValueRepository.findSystemValue(settingId)
                    .orElseGet(() -> null);
            merged.put(setting.getCode().getValue(), systemValue == null ? null : systemValue.getValue());
        }
        if (userId == null || userId.isBlank()) {
            return new EffectiveSettingsAppDto(merged);
        }
        for (SettingValueDomainAggregate userValue : settingValueRepository.findAllByUserId(userId)) {
            SettingDomainAggregate setting = settingRepository
                    .findById(new com.drizzlepal.domains.auth.domain.model.valueobject.SettingIdDomainValueObj(
                            userValue.getSettingId()))
                    .orElseGet(() -> null);
            if (setting != null) {
                merged.merge(setting.getCode().getValue(), userValue.getValue(), this::mergeJson);
            }
        }
        return new EffectiveSettingsAppDto(merged);
    }

    @Override
    public SettingAppDto getSystemSetting(String code) {
        SettingDomainAggregate setting = settingRepository.findByCode(code)
                .orElseThrow(() -> new SettingNotFoundExceptionDomainException(code));
        SettingValueDomainAggregate value = settingValueRepository.findSystemValue(setting.getId().getValue())
                .orElseGet(() -> null);
        return toResult(setting, value);
    }

    @Override
    public SettingAppDto updateSystemSetting(String code, String valueJson, String operatorId) {
        long start = System.currentTimeMillis();
        SettingDomainAggregate setting = settingRepository.findByCode(code)
                .orElseThrow(() -> new SettingNotFoundExceptionDomainException(code));
        validateJson(valueJson);
        boolean isNew = settingValueRepository.findSystemValue(setting.getId().getValue()).isEmpty();
        SettingValueDomainAggregate value = settingValueRepository.findSystemValue(setting.getId().getValue())
                .orElseGet(() -> new SettingValueDomainAggregate(java.util.UUID.randomUUID().toString(),
                        setting.getId().getValue(), SettingScopeTypeDomainEnum.SYSTEM, null, valueJson));
        value.setValue(valueJson);
        if (isNew) {
            value.markCreated(operatorId);
        }
        value.markUpdated(operatorId);
        settingValueRepository.save(value);
        domainLogger.trace(System.currentTimeMillis() - start, "更新系统设置",
                Map.of("operatorId", operatorId, "code", code));
        return toResult(setting, value);
    }

    private SettingAppDto toResult(SettingDomainAggregate setting, SettingValueDomainAggregate value) {
        return new SettingAppDto(setting.getId().getValue(), setting.getCode().getValue(), setting.getName(),
                setting.getDescription(), setting.getSettingType(), setting.getOptions(), setting.getPlaceholder(),
                setting.isRequired(), setting.getSort(), setting.getTagIds(),
                value == null ? null : value.getCreatedBy(), value == null ? null : value.getUpdatedBy(),
                value == null ? null : value.getCreatedAt(), value == null ? null : value.getUpdatedAt(),
                value == null ? null : value.getValue());
    }

    private void validateJson(String valueJson) {
        if (valueJson == null || valueJson.isBlank()) {
            throw new IllegalArgumentException("设置值不能为空");
        }
        try {
            objectMapper.readTree(valueJson);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("设置值不是合法 JSON", e);
        }
    }

    private String mergeJson(String systemValueJson, String userValueJson) {
        if (userValueJson == null || userValueJson.isBlank()) {
            return systemValueJson;
        }
        if (systemValueJson == null || systemValueJson.isBlank()) {
            return userValueJson;
        }
        try {
            JsonNode systemNode = objectMapper.readTree(systemValueJson);
            JsonNode userNode = objectMapper.readTree(userValueJson);
            JsonNode merged = deepMerge(systemNode.deepCopy(), userNode);
            return objectMapper.writeValueAsString(merged);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("合并设置 JSON 失败", e);
        }
    }

    private JsonNode deepMerge(JsonNode base, JsonNode override) {
        if (base instanceof ObjectNode baseObject && override instanceof ObjectNode overrideObject) {
            overrideObject.fields().forEachRemaining(entry -> {
                JsonNode existing = baseObject.get(entry.getKey());
                baseObject.set(entry.getKey(),
                        existing == null ? entry.getValue() : deepMerge(existing, entry.getValue()));
            });
            return baseObject;
        }
        return override;
    }

}
