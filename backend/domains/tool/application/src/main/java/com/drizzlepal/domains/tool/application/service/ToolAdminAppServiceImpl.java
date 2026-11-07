package com.drizzlepal.domains.tool.application.service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.tool.application.dto.CreateToolAppDto;
import com.drizzlepal.domains.tool.application.dto.ToolAppDto;
import com.drizzlepal.domains.tool.application.dto.UpdateToolAppDto;
import com.drizzlepal.domains.tool.application.port.ToolAuthorizationAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolCodeDuplicateExceptionDomainException;
import com.drizzlepal.domains.tool.domain.exception.ToolNotFoundExceptionDomainException;
import com.drizzlepal.domains.tool.domain.exception.ToolTagNotFoundExceptionDomainException;
import com.drizzlepal.domains.tool.domain.model.aggregate.ToolDomainAggregate;
import com.drizzlepal.domains.tool.domain.model.enums.ToolCategoryDomainEnum;
import com.drizzlepal.domains.tool.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.tool.domain.model.valueobject.ToolIdDomainValueObj;
import com.drizzlepal.domains.tool.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.tool.domain.repository.ToolRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 工具管理应用服务实现。 */
public class ToolAdminAppServiceImpl implements ToolAdminAppService, ApplicationService {

    /**
     * 工具创建资源权限编码
     */
    private static final String RESOURCE_CREATE = "api.admin.tools.create";

    /**
     * 工具更新资源权限编码
     */
    private static final String RESOURCE_UPDATE = "api.admin.tools.update";

    /**
     * 工具详情资源权限编码
     */
    private static final String RESOURCE_DETAIL = "api.admin.tools.detail";

    /**
     * 工具分页资源权限编码
     */
    private static final String RESOURCE_PAGE = "api.admin.tools.page";

    /**
     * 工具删除资源权限编码
     */
    private static final String RESOURCE_DELETE = "api.admin.tools.delete";

    /**
     * 内置工具删除按钮权限编码
     */
    private static final String BUTTON_BUILTIN_DELETE = "button.admin.builtin.delete";

    /**
     * 工具仓储
     */
    private final ToolRepositoryDomainRepository toolRepository;

    /**
     * 域日志器
     */
    private final DomainLogger domainLogger;

    /**
     * 标签查询端口
     */
    private final TagQueryPortDomainPort tagQueryPort;

    /**
     * 工具授权应用端口
     */
    private final ToolAuthorizationAppPort toolAuthorizationPort;

    /**
     * 构造工具管理应用服务实现。
     *
     * @param toolRepository   工具仓储
     * @param domainLogger     领域日志器
     * @param tagQueryPort     标签查询端口
     * @param toolAuthorizationPort 工具授权应用端口
     */
    public ToolAdminAppServiceImpl(ToolRepositoryDomainRepository toolRepository, DomainLogger domainLogger,
            TagQueryPortDomainPort tagQueryPort, ToolAuthorizationAppPort toolAuthorizationPort) {
        this.toolRepository = toolRepository;
        this.domainLogger = domainLogger;
        this.tagQueryPort = tagQueryPort;
        this.toolAuthorizationPort = toolAuthorizationPort;
    }

    @Override
    public ToolAppDto create(CreateToolAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        toolAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_CREATE);
        ensureCodeUnique(null, command.getCode());
        List<TagInfoDomainValueObj> tags = resolveRequiredTags(command.getTagIds());
        ToolDomainAggregate tool = new ToolDomainAggregate(new ToolIdDomainValueObj(UUID.randomUUID().toString()),
                command.getCode(), command.getName(), command.getDescription(), parseCategory(command.getCategory()),
                command.getIcon(), command.getEnabled() == null || command.getEnabled(),
                command.getSortOrder() == null ? 0 : command.getSortOrder(), false, command.getTagIds());
        tool = toolRepository.save(tool);
        domainLogger.trace(System.currentTimeMillis() - start, "创建工具", Map.of("toolId", tool.getId().getValue(), "code",
                tool.getCode(), "name", tool.getName(), "category", tool.getCategory().name()));
        return toResult(tool, toTagIndex(tags));
    }

    @Override
    public ToolAppDto update(UpdateToolAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        toolAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_UPDATE);
        ToolDomainAggregate tool = requireTool(command.getId());
        List<TagInfoDomainValueObj> tags = resolveRequiredTags(command.getTagIds());
        if (command.getName() != null && !command.getName().isBlank()) {
            tool.setName(command.getName());
        }
        tool.setDescription(command.getDescription());
        if (command.getCategory() != null && !command.getCategory().isBlank()) {
            tool.setCategory(parseCategory(command.getCategory()));
        }
        tool.setIcon(command.getIcon());
        if (command.getEnabled() != null) {
            tool.setEnabled(command.getEnabled());
        }
        if (command.getSortOrder() != null) {
            tool.setSortOrder(command.getSortOrder());
        }
        tool.setTagIds(command.getTagIds());
        tool = toolRepository.save(tool);
        domainLogger.trace(System.currentTimeMillis() - start, "更新工具", Map.of("toolId", tool.getId().getValue(), "code",
                tool.getCode(), "name", tool.getName(), "enabled", tool.isEnabled()));
        return toResult(tool, toTagIndex(tags));
    }

    @Override
    public ToolAppDto findById(String id, String operatorId) {
        toolAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_DETAIL);
        return toResult(requireTool(id));
    }

    @Override
    public PageResult<ToolAppDto> page(Pageable pageable, String keyword, String category, String operatorId) {
        toolAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_PAGE);
        String normalizedCategory = category == null || category.isBlank() ? null : category.toUpperCase();
        PageResult<ToolDomainAggregate> toolPage = toolRepository.findPage(pageable.getPage(), pageable.getSize(),
                keyword, normalizedCategory, false, null);
        Map<String, TagInfoDomainValueObj> tagIndex = loadTagIndex(
                toolPage.getRecords().stream().flatMap(tool -> tool.getTagIds().stream()).distinct().toList());
        return new PageResult<>(toolPage.getRecords().stream().map(tool -> toResult(tool, tagIndex)).toList(),
                toolPage.getTotal(), toolPage.getPage(), toolPage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        long start = System.currentTimeMillis();
        toolAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_DELETE);
        ToolDomainAggregate tool = requireTool(id);
        tool.assertDeletable(toolAuthorizationPort.isResourceGranted(operatorId, BUTTON_BUILTIN_DELETE));
        toolRepository.deleteById(tool.getId());
        domainLogger.trace(System.currentTimeMillis() - start, "删除工具",
                Map.of("toolId", tool.getId().getValue(), "code", tool.getCode()));
    }

    private ToolDomainAggregate requireTool(String id) {
        return toolRepository.findById(new ToolIdDomainValueObj(id))
                .orElseThrow(() -> new ToolNotFoundExceptionDomainException(id));
    }

    private void ensureCodeUnique(String excludeId, String code) {
        if (toolRepository.existsByCode(code, excludeId)) {
            throw new ToolCodeDuplicateExceptionDomainException(code);
        }
    }

    private ToolCategoryDomainEnum parseCategory(String category) {
        if (category == null || category.isBlank()) {
            return ToolCategoryDomainEnum.ENCODING;
        }
        return ToolCategoryDomainEnum.valueOf(category.toUpperCase());
    }

    private List<TagInfoDomainValueObj> resolveRequiredTags(List<String> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return List.of();
        }
        List<TagInfoDomainValueObj> tags = tagQueryPort.findByIds(tagIds);
        Set<String> found = tags.stream().map(TagInfoDomainValueObj::getId).collect(Collectors.toSet());
        tagIds.stream().filter(tagId -> !found.contains(tagId)).findFirst().ifPresent(tagId -> {
            throw new ToolTagNotFoundExceptionDomainException(tagId);
        });
        return tags;
    }

    private Map<String, TagInfoDomainValueObj> loadTagIndex(List<String> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return Map.of();
        }
        return toTagIndex(tagQueryPort.findByIds(tagIds));
    }

    private Map<String, TagInfoDomainValueObj> toTagIndex(List<TagInfoDomainValueObj> tags) {
        // 标签可在多个工具间共享，索引遇到重复 id 时保留首个，避免 toMap 抛错。
        return tags.stream()
                .collect(Collectors.toMap(TagInfoDomainValueObj::getId, Function.identity(), (first, second) -> first));
    }

    private ToolAppDto toResult(ToolDomainAggregate tool) {
        return toResult(tool, loadTagIndex(tool.getTagIds()));
    }

    private ToolAppDto toResult(ToolDomainAggregate tool, Map<String, TagInfoDomainValueObj> tagIndex) {
        List<TagInfoDomainValueObj> tags = tool.getTagIds().stream().map(tagIndex::get).filter(Objects::nonNull)
                .toList();
        return new ToolAppDto(tool.getId().getValue(), tool.getCode(), tool.getName(), tool.getDescription(),
                tool.getCategory().name(), tool.getIcon(), tool.isEnabled(), tool.getSortOrder(), tool.isBuiltIn(),
                tags);
    }

}
