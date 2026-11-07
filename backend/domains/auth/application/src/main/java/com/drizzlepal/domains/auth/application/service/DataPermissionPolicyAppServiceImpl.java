package com.drizzlepal.domains.auth.application.service;

import java.util.List;
import java.util.Map;
import java.util.Set;

import com.drizzlepal.domains.auth.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.auth.application.dto.CreateDataPermissionPolicyAppDto;
import com.drizzlepal.domains.auth.application.dto.DataPermissionPolicyImpactAppDto;
import com.drizzlepal.domains.auth.application.dto.DataPermissionPolicyAppDto;
import com.drizzlepal.domains.auth.application.dto.ImportDataPermissionPoliciesAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateDataPermissionPolicyAppDto;
import com.drizzlepal.domains.auth.domain.exception.InvalidDataScopeExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicyDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePortDomainPort;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.common.application.service.ApplicationService;

public class DataPermissionPolicyAppServiceImpl implements DataPermissionPolicyAppService, ApplicationService {

    /**
     * 数据权限策略仓储
     */
    private final DataPermissionPolicyRepositoryDomainRepository dataPermissionPolicyRepository;

    /**
     * 授权服务
     */
    private final AuthorizationAppService authorizationService;

    /**
     * 权限缓存端口
     */
    private final PermissionCachePortDomainPort permissionCachePort;

    /**
     * 领域日志
     */
    private final DomainLogger domainLogger;

    /**
     * 构造数据权限策略应用服务。
     *
     * @param dataPermissionPolicyRepository 数据权限策略仓储
     * @param authorizationService           授权应用服务
     * @param permissionCachePort            权限缓存端口
     * @param domainLogger                   领域日志端口
     */
    public DataPermissionPolicyAppServiceImpl(
            DataPermissionPolicyRepositoryDomainRepository dataPermissionPolicyRepository,
            AuthorizationAppService authorizationService, PermissionCachePortDomainPort permissionCachePort,
            DomainLogger domainLogger) {
        this.dataPermissionPolicyRepository = dataPermissionPolicyRepository;
        this.authorizationService = authorizationService;
        this.permissionCachePort = permissionCachePort;
        this.domainLogger = domainLogger;
    }

    @Override
    public DataPermissionPolicyAppDto create(CreateDataPermissionPolicyAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.data-permission-policies.create");
        DataScopeTypeDomainEnum scopeType = parseScopeType(command.getScopeType());
        validateScopeValues(scopeType, command.getScopeValues());
        DataPermissionPolicyIdDomainValueObj id = new DataPermissionPolicyIdDomainValueObj(command.getId());
        DataPermissionPolicyDomainAggregate policy = new DataPermissionPolicyDomainAggregate(id,
                new RoleIdDomainValueObj(command.getRoleId()), new ResourceIdDomainValueObj(command.getResourceId()),
                scopeType, command.getScopeValues());
        dataPermissionPolicyRepository.save(policy);
        permissionCachePort.evictAll();
        domainLogger.trace(System.currentTimeMillis() - start, "创建数据权限策略", Map.of("policyId", id.getValue(), "roleId",
                command.getRoleId(), "resourceId", command.getResourceId(), "scopeType", scopeType.name()));
        return toResult(policy);
    }

    @Override
    public DataPermissionPolicyAppDto update(UpdateDataPermissionPolicyAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.data-permission-policies.update");
        DataPermissionPolicyIdDomainValueObj id = new DataPermissionPolicyIdDomainValueObj(command.getId());
        dataPermissionPolicyRepository.findById(id).orElseThrow(() -> new EntityNotFoundAppException("数据权限策略不存在"));
        DataScopeTypeDomainEnum scopeType = parseScopeType(command.getScopeType());
        validateScopeValues(scopeType, command.getScopeValues());
        DataPermissionPolicyDomainAggregate policy = new DataPermissionPolicyDomainAggregate(id,
                new RoleIdDomainValueObj(command.getRoleId()), new ResourceIdDomainValueObj(command.getResourceId()),
                scopeType, command.getScopeValues());
        dataPermissionPolicyRepository.save(policy);
        permissionCachePort.evictAll();
        domainLogger.trace(System.currentTimeMillis() - start, "更新数据权限策略", Map.of("policyId", id.getValue(), "roleId",
                command.getRoleId(), "resourceId", command.getResourceId(), "scopeType", scopeType.name()));
        return toResult(policy);
    }

    @Override
    public DataPermissionPolicyAppDto findById(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.data-permission-policies.detail");
        DataPermissionPolicyIdDomainValueObj policyId = new DataPermissionPolicyIdDomainValueObj(id);
        DataPermissionPolicyDomainAggregate policy = dataPermissionPolicyRepository.findById(policyId)
                .orElseThrow(() -> new EntityNotFoundAppException("数据权限策略不存在"));
        return toResult(policy);
    }

    @Override
    public PageResult<DataPermissionPolicyAppDto> page(Pageable pageable, String roleId, String resourceId,
            String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.data-permission-policies.page");
        PageResult<DataPermissionPolicyDomainAggregate> policyPage = dataPermissionPolicyRepository
                .findPage(pageable.getPage(), pageable.getSize(), roleId, resourceId);
        List<DataPermissionPolicyAppDto> records = policyPage.getRecords().stream().map(this::toResult).toList();
        return new PageResult<>(records, policyPage.getTotal(), policyPage.getPage(), policyPage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.data-permission-policies.delete");
        DataPermissionPolicyIdDomainValueObj policyId = new DataPermissionPolicyIdDomainValueObj(id);
        dataPermissionPolicyRepository.deleteById(policyId);
        permissionCachePort.evictAll();
        domainLogger.trace(System.currentTimeMillis() - start, "删除数据权限策略", Map.of("policyId", policyId.getValue()));
    }

    @Override
    public List<DataPermissionPolicyAppDto> importPolicies(ImportDataPermissionPoliciesAppDto command,
            String operatorId) {
        long start = System.currentTimeMillis();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.data-permission-policies.create");
        if (command == null || command.getPolicies() == null || command.getPolicies().isEmpty()) {
            return List.of();
        }
        List<DataPermissionPolicyDomainAggregate> policies = new java.util.ArrayList<>();
        Set<String> seenIds = new java.util.HashSet<>();
        for (CreateDataPermissionPolicyAppDto createCommand : command.getPolicies()) {
            if (createCommand.getId() != null && !seenIds.add(createCommand.getId())) {
                throw new InvalidDataScopeExceptionDomainException("导入清单中存在重复策略 ID: " + createCommand.getId());
            }
            DataScopeTypeDomainEnum scopeType = parseScopeType(createCommand.getScopeType());
            validateScopeValues(scopeType, createCommand.getScopeValues());
            DataPermissionPolicyIdDomainValueObj id = new DataPermissionPolicyIdDomainValueObj(createCommand.getId());
            policies.add(
                    new DataPermissionPolicyDomainAggregate(id, new RoleIdDomainValueObj(createCommand.getRoleId()),
                            new ResourceIdDomainValueObj(createCommand.getResourceId()), scopeType,
                            createCommand.getScopeValues()));
        }
        List<DataPermissionPolicyDomainAggregate> saved = dataPermissionPolicyRepository.saveAll(policies);
        permissionCachePort.evictAll();
        domainLogger.trace(System.currentTimeMillis() - start, "批量导入数据权限策略",
                Map.of("count", saved.size(), "operatorId", operatorId));
        return saved.stream().map(this::toResult).toList();
    }

    @Override
    public DataPermissionPolicyImpactAppDto previewImpact(String scopeType, String scopeValue, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.data-permission-policies.page");
        DataScopeTypeDomainEnum type = parseScopeType(scopeType);
        List<DataPermissionPolicyDomainAggregate> policies = dataPermissionPolicyRepository
                .findByScopeTypeAndValue(type.name(), scopeValue);
        List<DataPermissionPolicyAppDto> results = policies.stream().map(this::toResult).toList();
        return new DataPermissionPolicyImpactAppDto(type.name(), scopeValue, results);
    }

    private static DataScopeTypeDomainEnum parseScopeType(String scopeType) {
        try {
            return DataScopeTypeDomainEnum.valueOf(scopeType);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new InvalidDataScopeExceptionDomainException("不支持的数据权限策略类型: " + scopeType);
        }
    }

    private static void validateScopeValues(DataScopeTypeDomainEnum scopeType, List<String> scopeValues) {
        List<String> normalized = scopeValues == null ? List.of()
                : scopeValues.stream().filter(value -> value != null && !value.isBlank()).toList();
        if (scopeType.requiresScopeValues() && normalized.isEmpty()) {
            throw new InvalidDataScopeExceptionDomainException("策略类型 " + scopeType.name() + " 必须配置非空的 scopeValues");
        }
        if (!scopeType.requiresScopeValues() && !normalized.isEmpty()) {
            throw new InvalidDataScopeExceptionDomainException("策略类型 " + scopeType.name() + " 不允许配置 scopeValues");
        }
    }

    private DataPermissionPolicyAppDto toResult(DataPermissionPolicyDomainAggregate policy) {
        return new DataPermissionPolicyAppDto(policy.getId().getValue(), policy.getRoleId().getValue(),
                policy.getResourceId().getValue(), policy.getScopeType().name(), policy.getScopeValues(),
                policy.getCreatedAt(), policy.getUpdatedAt(), policy.getCreatedBy(), policy.getUpdatedBy());
    }

}
