package com.drizzlepal.domains.auth.application.admin;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.domain.structure.TreeBuilder;
import com.drizzlepal.domains.auth.application.admin.command.CreateOrganizationCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateOrganizationCommand;
import com.drizzlepal.domains.auth.application.admin.result.OrganizationResult;
import com.drizzlepal.domains.auth.application.admin.result.OrganizationTreeNode;
import com.drizzlepal.domains.auth.application.authorization.AuthorizationService;
import com.drizzlepal.domains.auth.application.exception.EntityNotFoundException;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.auth.application.query.OrganizationQuery;
import com.drizzlepal.domains.auth.domain.exception.OrganizationNameDuplicateException;
import com.drizzlepal.domains.auth.domain.model.aggregate.Organization;
import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationId;
import com.drizzlepal.domains.auth.domain.port.CategoryInfo;
import com.drizzlepal.domains.auth.domain.port.TagInfo;
import com.drizzlepal.domains.auth.domain.port.TagQueryPort;
import com.drizzlepal.domains.auth.domain.service.OrganizationTagValidator;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.repository.OrganizationRepository;

public class OrganizationAdminServiceImpl extends AbstractApplicationService implements OrganizationAdminService {

    private final OrganizationRepository organizationRepository;

    private final OrganizationQuery organizationQuery;

    private final AuthorizationService authorizationService;

    private final DomainLogger domainLogger;

    private final TagQueryPort tagQueryPort;

    private final OrganizationTagValidator organizationTagValidator;

    /**
     * 构造组织管理服务。
     *
     * @param organizationRepository
     *        组织仓储
     * @param organizationQuery
     *        组织查询
     * @param authorizationService
     *        授权服务
     * @param domainLogger
     *        领域日志
     * @param tagQueryPort
     *        标签查询端口
     * @param organizationTagValidator
     *        组织标签校验器
     */
    public OrganizationAdminServiceImpl(OrganizationRepository organizationRepository,
            OrganizationQuery organizationQuery, AuthorizationService authorizationService, DomainLogger domainLogger,
            TagQueryPort tagQueryPort, OrganizationTagValidator organizationTagValidator) {
        this.organizationRepository = organizationRepository;
        this.organizationQuery = organizationQuery;
        this.authorizationService = authorizationService;
        this.domainLogger = domainLogger;
        this.tagQueryPort = tagQueryPort;
        this.organizationTagValidator = organizationTagValidator;
    }

    @Override
    public OrganizationResult create(CreateOrganizationCommand command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.organizations.create");
        ensureNameUnique(null, command.getName());
        OrganizationId id = new OrganizationId(command.getId());
        OrganizationId parentId = command.getParentId() != null ? new OrganizationId(command.getParentId()) : null;
        Organization organization = new Organization(id, command.getName(), parentId, command.getSort(),
                OrganizationStatus.ACTIVE, command.getDescription());
        organization.setTagIds(command.getTagIds() != null ? command.getTagIds() : List.of());
        validateChildTags(parentId, organization.getTagIds());
        organizationRepository.save(organization);
        domainLogger.operation("创建组织 organizationId={} name={}", id.getValue(), command.getName());
        return toResult(organization);
    }

    @Override
    public OrganizationResult update(UpdateOrganizationCommand command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.organizations.update");
        OrganizationId id = new OrganizationId(command.getId());
        Organization organization = organizationRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("组织不存在"));
        ensureNameUnique(id, command.getName());
        organization.setName(command.getName());
        OrganizationId parentId = command.getParentId() != null ? new OrganizationId(command.getParentId()) : null;
        organization.setParentId(parentId);
        organization.setSort(command.getSort());
        organization.setDescription(command.getDescription());
        organization.setTagIds(command.getTagIds() != null ? command.getTagIds() : List.of());
        validateChildTags(parentId, organization.getTagIds());
        organizationRepository.save(organization);
        domainLogger.operation("更新组织 organizationId={} name={}", id.getValue(), command.getName());
        return toResult(organization);
    }

    @Override
    public OrganizationResult findById(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.organizations.detail");
        OrganizationId organizationId = new OrganizationId(id);
        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new EntityNotFoundException("组织不存在"));
        return toResult(organization);
    }

    @Override
    public List<OrganizationTreeNode> findTree(String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.organizations.tree");
        List<Organization> all = organizationRepository.findAll();
        return buildTree(all, null);
    }

    @Override
    public PageResult<OrganizationResult> page(Pageable pageable, String keyword, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.organizations.page");
        PageResult<Organization> organizationPage = organizationQuery.findPage(pageable.getPage(), pageable.getSize(),
                keyword);
        List<OrganizationResult> records = organizationPage.getRecords().stream().map(this::toResult).toList();
        return new PageResult<>(records, organizationPage.getTotal(), organizationPage.getPage(),
                organizationPage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.organizations.delete");
        OrganizationId organizationId = new OrganizationId(id);
        organizationRepository.deleteById(organizationId);
        domainLogger.operation("删除组织 organizationId={}", organizationId.getValue());
    }

    @Override
    public OrganizationResult activate(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "启用", Organization::activate);
    }

    @Override
    public OrganizationResult deactivate(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "停用", Organization::deactivate);
    }

    private OrganizationResult applyStatusTransition(String id, String operatorId, String action,
            java.util.function.Consumer<Organization> transition) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.organizations.update");
        OrganizationId organizationId = new OrganizationId(id);
        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new EntityNotFoundException("组织不存在"));
        transition.accept(organization);
        organizationRepository.save(organization);
        domainLogger.operation("{}组织 organizationId={} status={}", action, organizationId.getValue(),
                organization.getStatus().name());
        return toResult(organization);
    }

    private void validateChildTags(OrganizationId parentId, List<String> childTagIds) {
        if (parentId == null || childTagIds == null || childTagIds.isEmpty()) {
            return;
        }
        Organization parent = organizationRepository.findById(parentId)
                .orElseThrow(() -> new EntityNotFoundException("父组织不存在"));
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
        Map<String, TagInfo> tagInfoMap = tagQueryPort.findByIds(new java.util.ArrayList<>(allTagIds)).stream()
                .collect(Collectors.toMap(TagInfo::getId, t -> t));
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
        List<CategoryInfo> categoryTree = tagQueryPort.findCategoryTree();
        organizationTagValidator.validateChildTags(parentCategoryIds, childCategoryIds, categoryTree);
    }

    private void ensureNameUnique(OrganizationId id, String name) {
        if (organizationRepository.existsByNameAndIdNot(name, id)) {
            throw new OrganizationNameDuplicateException(name);
        }
    }

    private List<OrganizationTreeNode> buildTree(List<Organization> all, OrganizationId parentId) {
        return TreeBuilder.build(all, parentId, Organization::getParentId, Organization::getId,
                (org, children) -> new OrganizationTreeNode(org.getId().getValue(), org.getName(),
                        org.getParentId() != null ? org.getParentId().getValue() : null, org.getSort(), org.getStatus(),
                        org.getDescription(), org.getTagIds(), org.getCreatedAt(), org.getUpdatedAt(),
                        org.getCreatedBy(), org.getUpdatedBy(), children));
    }

    private OrganizationResult toResult(Organization organization) {
        return new OrganizationResult(organization.getId().getValue(), organization.getName(),
                organization.getParentId() != null ? organization.getParentId().getValue() : null,
                organization.getSort(), organization.getStatus(), organization.getDescription(),
                organization.getTagIds(), organization.getCreatedAt(), organization.getUpdatedAt(),
                organization.getCreatedBy(), organization.getUpdatedBy());
    }

}
