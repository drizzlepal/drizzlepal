package com.drizzlepal.domains.auth.application.service;

import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.auth.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.auth.application.dto.CreateDataPermissionPolicyAppDto;
import com.drizzlepal.domains.auth.application.dto.DataPermissionPolicyImpactAppDto;
import com.drizzlepal.domains.auth.application.dto.DataPermissionPolicyAppDto;
import com.drizzlepal.domains.auth.application.dto.ImportDataPermissionPoliciesAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateDataPermissionPolicyAppDto;
import com.drizzlepal.domains.auth.domain.exception.InvalidDataScopeException;
import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicy;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeType;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePort;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.common.application.service.ApplicationService;

public class DataPermissionPolicyAppServiceImpl implements DataPermissionPolicyAppService, ApplicationService {

    private final DataPermissionPolicyRepository dataPermissionPolicyRepository;

    private final AuthorizationAppService authorizationService;

    private final PermissionCachePort permissionCachePort;

    private final DomainLogger domainLogger;

    public DataPermissionPolicyAppServiceImpl(DataPermissionPolicyRepository dataPermissionPolicyRepository,
            AuthorizationAppService authorizationService, PermissionCachePort permissionCachePort,
            DomainLogger domainLogger) {
        this.dataPermissionPolicyRepository = dataPermissionPolicyRepository;
        this.authorizationService = authorizationService;
        this.permissionCachePort = permissionCachePort;
        this.domainLogger = domainLogger;
    }

    @Override
    public DataPermissionPolicyAppDto create(CreateDataPermissionPolicyAppDto command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.data-permission-policies.create");
        DataScopeType scopeType = parseScopeType(command.getScopeType());
        validateScopeValues(scopeType, command.getScopeValues());
        DataPermissionPolicyId id = new DataPermissionPolicyId(command.getId());
        DataPermissionPolicy policy = new DataPermissionPolicy(id, new RoleId(command.getRoleId()),
                new ResourceId(command.getResourceId()), scopeType, command.getScopeValues());
        dataPermissionPolicyRepository.save(policy);
        permissionCachePort.evictAll();
        domainLogger.operation("创建数据权限策略 policyId={} roleId={} resourceId={} scopeType={}", id.getValue(),
                command.getRoleId(), command.getResourceId(), scopeType.name());
        return toResult(policy);
    }

    @Override
    public DataPermissionPolicyAppDto update(UpdateDataPermissionPolicyAppDto command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.data-permission-policies.update");
        DataPermissionPolicyId id = new DataPermissionPolicyId(command.getId());
        dataPermissionPolicyRepository.findById(id).orElseThrow(() -> new EntityNotFoundAppException("数据权限策略不存在"));
        DataScopeType scopeType = parseScopeType(command.getScopeType());
        validateScopeValues(scopeType, command.getScopeValues());
        DataPermissionPolicy policy = new DataPermissionPolicy(id, new RoleId(command.getRoleId()),
                new ResourceId(command.getResourceId()), scopeType, command.getScopeValues());
        dataPermissionPolicyRepository.save(policy);
        permissionCachePort.evictAll();
        domainLogger.operation("更新数据权限策略 policyId={} roleId={} resourceId={} scopeType={}", id.getValue(),
                command.getRoleId(), command.getResourceId(), scopeType.name());
        return toResult(policy);
    }

    @Override
    public DataPermissionPolicyAppDto findById(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.data-permission-policies.detail");
        DataPermissionPolicyId policyId = new DataPermissionPolicyId(id);
        DataPermissionPolicy policy = dataPermissionPolicyRepository.findById(policyId)
                .orElseThrow(() -> new EntityNotFoundAppException("数据权限策略不存在"));
        return toResult(policy);
    }

    @Override
    public PageResult<DataPermissionPolicyAppDto> page(Pageable pageable, String roleId, String resourceId,
            String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.data-permission-policies.page");
        PageResult<DataPermissionPolicy> policyPage = dataPermissionPolicyRepository.findPage(pageable.getPage(),
                pageable.getSize(), roleId, resourceId);
        List<DataPermissionPolicyAppDto> records = policyPage.getRecords().stream().map(this::toResult).toList();
        return new PageResult<>(records, policyPage.getTotal(), policyPage.getPage(), policyPage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.data-permission-policies.delete");
        DataPermissionPolicyId policyId = new DataPermissionPolicyId(id);
        dataPermissionPolicyRepository.deleteById(policyId);
        permissionCachePort.evictAll();
        domainLogger.operation("删除数据权限策略 policyId={}", policyId.getValue());
    }

    @Override
    public List<DataPermissionPolicyAppDto> importPolicies(ImportDataPermissionPoliciesAppDto command,
            String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.data-permission-policies.create");
        if (command == null || command.policies() == null || command.policies().isEmpty()) {
            return List.of();
        }
        List<DataPermissionPolicy> policies = new java.util.ArrayList<>();
        Set<String> seenIds = new java.util.HashSet<>();
        for (CreateDataPermissionPolicyAppDto createCommand : command.policies()) {
            if (createCommand.getId() != null && !seenIds.add(createCommand.getId())) {
                throw new InvalidDataScopeException("导入清单中存在重复策略 ID: " + createCommand.getId());
            }
            DataScopeType scopeType = parseScopeType(createCommand.getScopeType());
            validateScopeValues(scopeType, createCommand.getScopeValues());
            DataPermissionPolicyId id = new DataPermissionPolicyId(createCommand.getId());
            policies.add(new DataPermissionPolicy(id, new RoleId(createCommand.getRoleId()),
                    new ResourceId(createCommand.getResourceId()), scopeType, createCommand.getScopeValues()));
        }
        List<DataPermissionPolicy> saved = dataPermissionPolicyRepository.saveAll(policies);
        permissionCachePort.evictAll();
        domainLogger.operation("批量导入数据权限策略 count={} operatorId={}", saved.size(), operatorId);
        return saved.stream().map(this::toResult).toList();
    }

    @Override
    public DataPermissionPolicyImpactAppDto previewImpact(String scopeType, String scopeValue, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.data-permission-policies.page");
        DataScopeType type = parseScopeType(scopeType);
        List<DataPermissionPolicy> policies = dataPermissionPolicyRepository.findByScopeTypeAndValue(type.name(),
                scopeValue);
        List<DataPermissionPolicyAppDto> results = policies.stream().map(this::toResult).toList();
        return new DataPermissionPolicyImpactAppDto(type.name(), scopeValue, results);
    }

    private static DataScopeType parseScopeType(String scopeType) {
        try {
            return DataScopeType.valueOf(scopeType);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new InvalidDataScopeException("不支持的数据权限策略类型: " + scopeType);
        }
    }

    private static void validateScopeValues(DataScopeType scopeType, List<String> scopeValues) {
        List<String> normalized = scopeValues == null ? List.of()
                : scopeValues.stream().filter(value -> value != null && !value.isBlank()).toList();
        if (scopeType.requiresScopeValues() && normalized.isEmpty()) {
            throw new InvalidDataScopeException("策略类型 " + scopeType.name() + " 必须配置非空的 scopeValues");
        }
        if (!scopeType.requiresScopeValues() && !normalized.isEmpty()) {
            throw new InvalidDataScopeException("策略类型 " + scopeType.name() + " 不允许配置 scopeValues");
        }
    }

    private DataPermissionPolicyAppDto toResult(DataPermissionPolicy policy) {
        return new DataPermissionPolicyAppDto(policy.getId().getValue(), policy.getRoleId().getValue(),
                policy.getResourceId().getValue(), policy.getScopeType().name(), policy.getScopeValues(),
                policy.getCreatedAt(), policy.getUpdatedAt(), policy.getCreatedBy(), policy.getUpdatedBy());
    }

}
