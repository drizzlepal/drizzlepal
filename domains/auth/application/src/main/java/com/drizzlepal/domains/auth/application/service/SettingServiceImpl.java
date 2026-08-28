package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;

import java.util.LinkedHashMap;
import java.util.Map;

import com.drizzlepal.domains.auth.application.service.command.UpdateSettingCommand;
import com.drizzlepal.domains.auth.application.service.result.EffectiveSettingResult;
import com.drizzlepal.domains.auth.application.service.result.EffectiveSettingsResult;
import com.drizzlepal.domains.auth.application.service.result.SettingResult;
import com.drizzlepal.domains.auth.domain.model.aggregate.SettingEntry;
import com.drizzlepal.domains.auth.domain.model.enums.SettingScopeType;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.domain.repository.SettingEntryRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

public class SettingServiceImpl extends AbstractApplicationService implements SettingService {

    private final SettingEntryRepository settingEntryRepository;

    private final DomainLogger domainLogger;

    private final ObjectMapper objectMapper;

    public SettingServiceImpl(SettingEntryRepository settingEntryRepository, DomainLogger domainLogger,
            ObjectMapper objectMapper) {
        this.settingEntryRepository = settingEntryRepository;
        this.domainLogger = domainLogger;
        this.objectMapper = objectMapper;
    }

    @Override
    public SettingResult getCurrentUserSetting(String key, String userId) {
        return toResult(settingEntryRepository.findByUserId(key, new UserId(userId))
                .orElse(new SettingEntry(key, SettingScopeType.USER, userId, null)));
    }

    @Override
    public SettingResult updateCurrentUserSetting(UpdateSettingCommand command, String userId) {
        validateJson(command.getValueJson());
        SettingEntry settingEntry = new SettingEntry(command.getKey(), SettingScopeType.USER, userId,
                command.getValueJson());
        SettingEntry saved = settingEntryRepository.save(settingEntry);
        domainLogger.operation("更新用户设置 userId={} key={}", userId, command.getKey());
        return toResult(saved);
    }

    @Override
    public EffectiveSettingResult getEffectiveSetting(String key, String userId) {
        SettingEntry system = settingEntryRepository.findSystem(key)
                .orElse(new SettingEntry(key, SettingScopeType.SYSTEM, null, null));
        if (userId == null || userId.isBlank()) {
            return new EffectiveSettingResult(key, system.getValueJson());
        }
        SettingEntry user = settingEntryRepository.findByUserId(key, new UserId(userId)).orElse(null);
        return new EffectiveSettingResult(key,
                mergeJson(system.getValueJson(), user == null ? null : user.getValueJson()));
    }

    @Override
    public EffectiveSettingsResult getEffectiveSettings(String userId) {
        Map<String, String> merged = new LinkedHashMap<>();
        for (SettingEntry systemEntry : settingEntryRepository.findAllSystem()) {
            merged.put(systemEntry.getSettingKey(), systemEntry.getValueJson());
        }
        if (userId == null || userId.isBlank()) {
            return new EffectiveSettingsResult(merged);
        }
        for (SettingEntry userEntry : settingEntryRepository.findAllByUserId(new UserId(userId))) {
            merged.merge(userEntry.getSettingKey(), userEntry.getValueJson(), this::mergeJson);
        }
        return new EffectiveSettingsResult(merged);
    }

    public static SettingResult toResult(SettingEntry settingEntry) {
        return new SettingResult(settingEntry.getSettingKey(), settingEntry.getScopeType().name(),
                settingEntry.getScopeId(), settingEntry.getValueJson(), settingEntry.getCreatedBy(),
                settingEntry.getUpdatedBy(), settingEntry.getCreatedAt(), settingEntry.getUpdatedAt());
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
