package com.drizzlepal.domains.auth.application.admin;

import java.util.ArrayList;
import java.util.List;

import com.drizzlepal.domains.auth.application.admin.command.CreateOrganizationCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateOrganizationCommand;
import com.drizzlepal.domains.auth.application.admin.result.OrganizationResult;
import com.drizzlepal.domains.auth.application.admin.result.OrganizationTreeNode;
import com.drizzlepal.domains.auth.application.model.DomainApplicationPage;
import com.drizzlepal.domains.auth.application.model.Pageable;
import com.drizzlepal.domains.auth.application.query.OrganizationQuery;
import com.drizzlepal.domains.auth.domain.model.aggregate.Organization;
import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationId;
import com.drizzlepal.domains.auth.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.repository.OrganizationRepository;

public class OrganizationAdminServiceImpl implements OrganizationAdminService {

    private final OrganizationRepository organizationRepository;

    private final OrganizationQuery organizationQuery;

    private final DomainLogger domainLogger;

    public OrganizationAdminServiceImpl(OrganizationRepository organizationRepository,
            OrganizationQuery organizationQuery, DomainLogger domainLogger) {
        this.organizationRepository = organizationRepository;
        this.organizationQuery = organizationQuery;
        this.domainLogger = domainLogger;
    }

    @Override
    public OrganizationResult create(CreateOrganizationCommand command) {
        OrganizationId id = new OrganizationId(command.getId());
        OrganizationId parentId = command.getParentId() != null ? new OrganizationId(command.getParentId()) : null;
        Organization organization = new Organization(id, command.getName(), parentId, command.getSort(),
                command.getStatus(), command.getDescription());
        organizationRepository.save(organization);
        domainLogger.operation("创建组织 organizationId={} name={}", id.getValue(), command.getName());
        return toResult(organization);
    }

    @Override
    public OrganizationResult update(UpdateOrganizationCommand command) {
        OrganizationId id = new OrganizationId(command.getId());
        Organization organization = organizationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("组织不存在"));
        organization.setName(command.getName());
        organization.setParentId(command.getParentId() != null ? new OrganizationId(command.getParentId()) : null);
        organization.setSort(command.getSort());
        organization.setStatus(command.getStatus());
        organization.setDescription(command.getDescription());
        organizationRepository.save(organization);
        domainLogger.operation("更新组织 organizationId={} name={}", id.getValue(), command.getName());
        return toResult(organization);
    }

    @Override
    public OrganizationResult findById(String id) {
        OrganizationId organizationId = new OrganizationId(id);
        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new IllegalArgumentException("组织不存在"));
        return toResult(organization);
    }

    @Override
    public List<OrganizationTreeNode> findTree() {
        List<Organization> all = organizationRepository.findAll();
        return buildTree(all, null);
    }

    @Override
    public DomainApplicationPage<OrganizationResult> page(Pageable pageable, String keyword) {
        DomainApplicationPage<Organization> organizationPage = organizationQuery.findPage(pageable.getPage(),
                pageable.getSize(), keyword);
        List<OrganizationResult> records = organizationPage.getRecords().stream().map(this::toResult).toList();
        return new DomainApplicationPage<>(records, organizationPage.getTotal(), organizationPage.getPage(),
                organizationPage.getSize());
    }

    @Override
    public void delete(String id) {
        OrganizationId organizationId = new OrganizationId(id);
        organizationRepository.deleteById(organizationId);
        domainLogger.operation("删除组织 organizationId={}", organizationId.getValue());
    }

    private List<OrganizationTreeNode> buildTree(List<Organization> all, OrganizationId parentId) {
        List<OrganizationTreeNode> nodes = new ArrayList<>();
        for (Organization org : all) {
            if (parentId == null && org.getParentId() == null
                    || parentId != null && parentId.equals(org.getParentId())) {
                nodes.add(new OrganizationTreeNode(org.getId().getValue(), org.getName(),
                        org.getParentId() != null ? org.getParentId().getValue() : null, org.getSort(), org.getStatus(),
                        org.getDescription(), buildTree(all, org.getId())));
            }
        }
        return nodes;
    }

    private OrganizationResult toResult(Organization organization) {
        return new OrganizationResult(organization.getId().getValue(), organization.getName(),
                organization.getParentId() != null ? organization.getParentId().getValue() : null,
                organization.getSort(), organization.getStatus(), organization.getDescription());
    }

}
