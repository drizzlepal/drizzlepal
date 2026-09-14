package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;

import java.util.LinkedHashMap;
import java.util.Map;

import com.drizzlepal.domains.auth.application.service.result.EffectiveSettingResult;
import com.drizzlepal.domains.auth.application.service.result.EffectiveSettingsResult;
import com.drizzlepal.domains.auth.application.service.result.SettingResult;
import com.drizzlepal.domains.auth.domain.exception.SettingNotFoundException;
import com.drizzlepal.domains.auth.domain.model.aggregate.Setting;
import com.drizzlepal.domains.auth.domain.model.aggregate.SettingValue;
import com.drizzlepal.domains.auth.domain.model.enums.SettingScopeType;
import com.drizzlepal.domains.auth.domain.repository.SettingRepository;
import com.drizzlepal.domains.auth.domain.repository.SettingValueRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

/** 设置值服务实现。 */
public class SettingValueServiceImpl extends AbstractApplicationService implements SettingValueService {

    private final SettingRepository settingRepository;

    private final SettingValueRepository settingValueRepository;

    private final DomainLogger domainLogger;

    private final ObjectMapper objectMapper;

    /**
     * 构造设置值服务。
     *
     * @param settingRepository
     *        设置仓储
     * @param settingValueRepository
     *        设置值仓储
     * @param domainLogger
     *        领域日志
     * @param objectMapper
     *        JSON对象映射器
     */
    public SettingValueServiceImpl(SettingRepository settingRepository, SettingValueRepository settingValueRepository,
            DomainLogger domainLogger, ObjectMapper objectMapper) {
        this.settingRepository = settingRepository;
        this.settingValueRepository = settingValueRepository;
        this.domainLogger = domainLogger;
        this.objectMapper = objectMapper;
    }

    @Override
    public SettingResult getUserSetting(String code, String userId) {
        Setting setting = settingRepository.findByCode(code).orElseThrow(() -> new SettingNotFoundException(code));
        SettingValue value = settingValueRepository.findUserValue(setting.getId().getValue(), userId).orElse(null);
        return toResult(setting, value);
    }

    @Override
    public SettingResult updateUserSetting(String code, String valueJson, String userId) {
        Setting setting = settingRepository.findByCode(code).orElseThrow(() -> new SettingNotFoundException(code));
        validateJson(valueJson);
        boolean isNew = settingValueRepository.findUserValue(setting.getId().getValue(), userId).isEmpty();
        SettingValue value = settingValueRepository.findUserValue(setting.getId().getValue(), userId)
                .orElse(new SettingValue(java.util.UUID.randomUUID().toString(), setting.getId().getValue(),
                        SettingScopeType.USER, userId, valueJson));
        value.setValue(valueJson);
        if (isNew) {
            value.markCreated(userId);
        }
        value.markUpdated(userId);
        settingValueRepository.save(value);
        domainLogger.operation("更新用户设置 userId={} code={}", userId, code);
        return toResult(setting, value);
    }

    @Override
    public EffectiveSettingResult getEffectiveSetting(String code, String userId) {
        Setting setting = settingRepository.findByCode(code).orElseThrow(() -> new SettingNotFoundException(code));
        String settingId = setting.getId().getValue();
        SettingValue systemValue = settingValueRepository.findSystemValue(settingId).orElse(null);
        if (userId == null || userId.isBlank()) {
            return new EffectiveSettingResult(code, systemValue == null ? null : systemValue.getValue());
        }
        SettingValue userValue = settingValueRepository.findUserValue(settingId, userId).orElse(null);
        String merged = mergeJson(systemValue == null ? null : systemValue.getValue(),
                userValue == null ? null : userValue.getValue());
        return new EffectiveSettingResult(code, merged);
    }

    @Override
    public EffectiveSettingsResult getEffectiveSettings(String userId) {
        Map<String, String> merged = new LinkedHashMap<>();
        for (Setting setting : settingRepository.findAll()) {
            String settingId = setting.getId().getValue();
            SettingValue systemValue = settingValueRepository.findSystemValue(settingId).orElse(null);
            merged.put(setting.getCode().getValue(), systemValue == null ? null : systemValue.getValue());
        }
        if (userId == null || userId.isBlank()) {
            return new EffectiveSettingsResult(merged);
        }
        for (SettingValue userValue : settingValueRepository.findAllByUserId(userId)) {
            Setting setting = settingRepository.findById(
                    new com.drizzlepal.domains.auth.domain.model.valueobject.SettingId(userValue.getSettingId()))
                    .orElse(null);
            if (setting != null) {
                merged.merge(setting.getCode().getValue(), userValue.getValue(), this::mergeJson);
            }
        }
        return new EffectiveSettingsResult(merged);
    }

    @Override
    public SettingResult getSystemSetting(String code) {
        Setting setting = settingRepository.findByCode(code).orElseThrow(() -> new SettingNotFoundException(code));
        SettingValue value = settingValueRepository.findSystemValue(setting.getId().getValue()).orElse(null);
        return toResult(setting, value);
    }

    @Override
    public SettingResult updateSystemSetting(String code, String valueJson, String operatorId) {
        Setting setting = settingRepository.findByCode(code).orElseThrow(() -> new SettingNotFoundException(code));
        validateJson(valueJson);
        boolean isNew = settingValueRepository.findSystemValue(setting.getId().getValue()).isEmpty();
        SettingValue value = settingValueRepository.findSystemValue(setting.getId().getValue())
                .orElse(new SettingValue(java.util.UUID.randomUUID().toString(), setting.getId().getValue(),
                        SettingScopeType.SYSTEM, null, valueJson));
        value.setValue(valueJson);
        if (isNew) {
            value.markCreated(operatorId);
        }
        value.markUpdated(operatorId);
        settingValueRepository.save(value);
        domainLogger.operation("更新系统设置 operatorId={} code={}", operatorId, code);
        return toResult(setting, value);
    }

    private SettingResult toResult(Setting setting, SettingValue value) {
        return new SettingResult(setting.getId().getValue(), setting.getCode().getValue(), setting.getName(),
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
