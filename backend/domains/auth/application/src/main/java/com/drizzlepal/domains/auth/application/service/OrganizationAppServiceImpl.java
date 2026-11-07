package com.drizzlepal.domains.auth.application.service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.application.service.TreeBuilder;
import com.drizzlepal.domains.auth.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.auth.application.dto.CreateOrganizationAppDto;
import com.drizzlepal.domains.auth.application.dto.OrganizationAppDto;
import com.drizzlepal.domains.auth.application.dto.OrganizationNodeAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateOrganizationAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.auth.domain.exception.OrganizationNameDuplicateExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.aggregate.OrganizationDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.CategoryInfoDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.auth.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.repository.OrganizationRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

public class OrganizationAppServiceImpl implements OrganizationAppService, ApplicationService {

    /**
     * 组织仓储
     */
    private final OrganizationRepositoryDomainRepository organizationRepository;

    /**
     * 授权服务
     */
    private final AuthorizationAppService authorizationService;

    /**
     * 领域日志
     */
    private final DomainLogger domainLogger;

    /**
     * 标签查询端口
     */
    private final TagQueryPortDomainPort tagQueryPort;

    /**
     * 组织标签校验器
     */
    private final OrganizationTagAppService organizationTagValidator;

    /**
     * 构造组织应用服务。
     *
     * @param organizationRepository    组织仓储
     * @param authorizationService      授权应用服务
     * @param domainLogger              领域日志端口
     * @param tagQueryPort              标签查询端口
     * @param organizationTagValidator  组织标签校验器
     */
    public OrganizationAppServiceImpl(OrganizationRepositoryDomainRepository organizationRepository,
            AuthorizationAppService authorizationService, DomainLogger domainLogger,
            TagQueryPortDomainPort tagQueryPort, OrganizationTagAppService organizationTagValidator) {
        this.organizationRepository = organizationRepository;
        this.authorizationService = authorizationService;
        this.domainLogger = domainLogger;
        this.tagQueryPort = tagQueryPort;
        this.organizationTagValidator = organizationTagValidator;
    }

    @Override
    public OrganizationAppDto create(CreateOrganizationAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.organizations.create");
        ensureNameUnique(null, command.getName());
        OrganizationIdDomainValueObj id = new OrganizationIdDomainValueObj(command.getId());
        OrganizationIdDomainValueObj parentId = command.getParentId() != null
                ? new OrganizationIdDomainValueObj(command.getParentId())
                : null;
        OrganizationDomainAggregate organization = new OrganizationDomainAggregate(id, command.getName(), parentId,
                command.getSort(), OrganizationStatusDomainEnum.ACTIVE, command.getDescription());
        organization.setTagIds(command.getTagIds() != null ? command.getTagIds() : List.of());
        validateChildTags(parentId, organization.getTagIds());
        organizationRepository.save(organization);
        domainLogger.trace(System.currentTimeMillis() - start, "创建组织",
                Map.of("organizationId", id.getValue(), "name", command.getName()));
        return toResult(organization);
    }

    @Override
    public OrganizationAppDto update(UpdateOrganizationAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.organizations.update");
        OrganizationIdDomainValueObj id = new OrganizationIdDomainValueObj(command.getId());
        OrganizationDomainAggregate organization = organizationRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundAppException("组织不存在"));
        ensureNameUnique(id, command.getName());
        organization.setName(command.getName());
        OrganizationIdDomainValueObj parentId = command.getParentId() != null
                ? new OrganizationIdDomainValueObj(command.getParentId())
                : null;
        organization.setParentId(parentId);
        organization.setSort(command.getSort());
        organization.setDescription(command.getDescription());
        organization.setTagIds(command.getTagIds() != null ? command.getTagIds() : List.of());
        validateChildTags(parentId, organization.getTagIds());
        organizationRepository.save(organization);
        domainLogger.trace(System.currentTimeMillis() - start, "更新组织",
                Map.of("organizationId", id.getValue(), "name", command.getName()));
        return toResult(organization);
    }

    @Override
    public OrganizationAppDto findById(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.organizations.detail");
        OrganizationIdDomainValueObj organizationId = new OrganizationIdDomainValueObj(id);
        OrganizationDomainAggregate organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new EntityNotFoundAppException("组织不存在"));
        return toResult(organization);
    }

    @Override
    public List<OrganizationNodeAppDto> findTree(String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.organizations.tree");
        List<OrganizationDomainAggregate> all = organizationRepository.findAll();
        return buildTree(all, null);
    }

    @Override
    public PageResult<OrganizationAppDto> page(Pageable pageable, String keyword, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.organizations.page");
        PageResult<OrganizationDomainAggregate> organizationPage = organizationRepository.findPage(pageable.getPage(),
                pageable.getSize(), keyword);
        List<OrganizationAppDto> records = organizationPage.getRecords().stream().map(this::toResult).toList();
        return new PageResult<>(records, organizationPage.getTotal(), organizationPage.getPage(),
                organizationPage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.organizations.delete");
        OrganizationIdDomainValueObj organizationId = new OrganizationIdDomainValueObj(id);
        organizationRepository.deleteById(organizationId);
        domainLogger.trace(System.currentTimeMillis() - start, "删除组织",
                Map.of("organizationId", organizationId.getValue()));
    }

    @Override
    public OrganizationAppDto activate(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "启用", OrganizationDomainAggregate::activate);
    }

    @Override
    public OrganizationAppDto deactivate(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "停用", OrganizationDomainAggregate::deactivate);
    }

    private OrganizationAppDto applyStatusTransition(String id, String operatorId, String action,
            java.util.function.Consumer<OrganizationDomainAggregate> transition) {
        long start = System.currentTimeMillis();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.organizations.update");
        OrganizationIdDomainValueObj organizationId = new OrganizationIdDomainValueObj(id);
        OrganizationDomainAggregate organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new EntityNotFoundAppException("组织不存在"));
        transition.accept(organization);
        organizationRepository.save(organization);
        domainLogger.trace(System.currentTimeMillis() - start, "{}组织".formatted(action),
                Map.of("organizationId", organizationId.getValue(), "status", organization.getStatus().name()));
        return toResult(organization);
    }

    private void validateChildTags(OrganizationIdDomainValueObj parentId, List<String> childTagIds) {
        if (parentId == null || childTagIds == null || childTagIds.isEmpty()) {
            return;
        }
        OrganizationDomainAggregate parent = organizationRepository.findById(parentId)
                .orElseThrow(() -> new EntityNotFoundAppException("父组织不存在"));
        List<String> parentTagIds = parent.getTagIds();
        if (parentTagIds == null || parentTagIds.isEmpty()) {
            return;
        }
        java.util.Set<String> allTagIds = new java.util.HashSet<>();
        allTagIds.addAll(parentTagIds.stream().filter(id -> id != null && !id.isBlank()).toList());
        allTagIds.addAll(childTagIds.stream().filter(id -> id != null && !id.isBlank()).toList());
        if (allTagIds.isEmpty()) {
            return;
        }
        Map<String, TagInfoDomainValueObj> tagInfoMap = tagQueryPort.findByIds(new java.util.ArrayList<>(allTagIds))
                .stream().collect(Collectors.toMap(TagInfoDomainValueObj::getId, t -> t));
        Set<String> parentCategoryIds = parentTagIds.stream().filter(id -> id != null && !id.isBlank())
                .map(id -> tagInfoMap.get(id)).filter(tag -> tag != null).flatMap(tag -> tag.getCategoryIds().stream())
                .collect(Collectors.toSet());
        // 标签可同时属于多个类别：子标签只要「任一」类别落在父类别允许集合内即合法
        Set<String> childCategoryIds = childTagIds.stream().filter(id -> id != null && !id.isBlank())
                .map(id -> tagInfoMap.get(id)).filter(tag -> tag != null).flatMap(tag -> tag.getCategoryIds().stream())
                .collect(Collectors.toSet());
        if (parentCategoryIds.isEmpty() || childCategoryIds.isEmpty()) {
            return;
        }
        List<CategoryInfoDomainValueObj> categoryTree = tagQueryPort.findCategoryTree();
        organizationTagValidator.validateChildTags(parentCategoryIds, childCategoryIds, categoryTree);
    }

    private void ensureNameUnique(OrganizationIdDomainValueObj id, String name) {
        if (organizationRepository.existsByNameAndIdNot(name, id)) {
            throw new OrganizationNameDuplicateExceptionDomainException(name);
        }
    }

    private List<OrganizationNodeAppDto> buildTree(List<OrganizationDomainAggregate> all,
            OrganizationIdDomainValueObj parentId) {
        return TreeBuilder.build(all, parentId, OrganizationDomainAggregate::getParentId,
                OrganizationDomainAggregate::getId,
                (org, children) -> new OrganizationNodeAppDto(org.getId().getValue(), org.getName(),
                        org.getParentId() != null ? org.getParentId().getValue() : null, org.getSort(), org.getStatus(),
                        org.getDescription(), org.getTagIds(), org.getCreatedAt(), org.getUpdatedAt(),
                        org.getCreatedBy(), org.getUpdatedBy(), children));
    }

    private OrganizationAppDto toResult(OrganizationDomainAggregate organization) {
        return new OrganizationAppDto(organization.getId().getValue(), organization.getName(),
                organization.getParentId() != null ? organization.getParentId().getValue() : null,
                organization.getSort(), organization.getStatus(), organization.getDescription(),
                organization.getTagIds(), organization.getCreatedAt(), organization.getUpdatedAt(),
                organization.getCreatedBy(), organization.getUpdatedBy());
    }

}
