package com.drizzlepal.domains.tool.application.admin;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.tool.application.authorization.ToolAuthorizationPort;
import com.drizzlepal.domains.tool.application.command.CreateToolCommand;
import com.drizzlepal.domains.tool.application.command.UpdateToolCommand;
import com.drizzlepal.domains.tool.application.query.ToolQuery;
import com.drizzlepal.domains.tool.application.result.ToolResult;
import com.drizzlepal.domains.tool.domain.exception.ToolCodeDuplicateException;
import com.drizzlepal.domains.tool.domain.exception.ToolNotFoundException;
import com.drizzlepal.domains.tool.domain.exception.ToolTagNotFoundException;
import com.drizzlepal.domains.tool.domain.model.aggregate.Tool;
import com.drizzlepal.domains.tool.domain.model.enums.ToolCategory;
import com.drizzlepal.domains.tool.domain.model.valueobject.TagInfo;
import com.drizzlepal.domains.tool.domain.model.valueobject.ToolId;
import com.drizzlepal.domains.tool.domain.port.TagQueryPort;
import com.drizzlepal.domains.tool.domain.repository.ToolRepository;

/** 工具管理应用服务实现。 */
public class ToolAdminServiceImpl extends AbstractApplicationService implements ToolAdminService {

    private static final String RESOURCE_CREATE = "api.admin.tools.create";

    private static final String RESOURCE_UPDATE = "api.admin.tools.update";

    private static final String RESOURCE_DETAIL = "api.admin.tools.detail";

    private static final String RESOURCE_PAGE = "api.admin.tools.page";

    private static final String RESOURCE_DELETE = "api.admin.tools.delete";

    private static final String BUTTON_BUILTIN_DELETE = "button.admin.builtin.delete";

    private final ToolRepository toolRepository;

    private final ToolQuery toolQuery;

    private final DomainLogger domainLogger;

    private final TagQueryPort tagQueryPort;

    private final ToolAuthorizationPort toolAuthorizationPort;

    /**
     * 构造工具管理应用服务。
     *
     * @param toolRepository
     *        工具仓储
     * @param toolQuery
     *        工具读侧
     * @param domainLogger
     *        领域日志
     * @param tagQueryPort
     *        标签查询端口
     * @param toolAuthorizationPort
     *        工具授权端口
     */
    public ToolAdminServiceImpl(ToolRepository toolRepository, ToolQuery toolQuery, DomainLogger domainLogger,
            TagQueryPort tagQueryPort, ToolAuthorizationPort toolAuthorizationPort) {
        this.toolRepository = toolRepository;
        this.toolQuery = toolQuery;
        this.domainLogger = domainLogger;
        this.tagQueryPort = tagQueryPort;
        this.toolAuthorizationPort = toolAuthorizationPort;
    }

    @Override
    public ToolResult create(CreateToolCommand command, String operatorId) {
        toolAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_CREATE);
        ensureCodeUnique(null, command.getCode());
        List<TagInfo> tags = resolveRequiredTags(command.getTagIds());
        Tool tool = new Tool(new ToolId(UUID.randomUUID().toString()), command.getCode(), command.getName(),
                command.getDescription(), parseCategory(command.getCategory()), command.getIcon(),
                command.getEnabled() == null || command.getEnabled(), command.getSortOrder() == null ? 0
                        : command.getSortOrder(),
                false, command.getTagIds());
        tool = toolRepository.save(tool);
        domainLogger.operation("创建工具 toolId={} code={} name={} category={}", tool.getId().getValue(),
                tool.getCode(), tool.getName(), tool.getCategory().name());
        return toResult(tool, toTagIndex(tags));
    }

    @Override
    public ToolResult update(UpdateToolCommand command, String operatorId) {
        toolAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_UPDATE);
        Tool tool = requireTool(command.getId());
        List<TagInfo> tags = resolveRequiredTags(command.getTagIds());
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
        domainLogger.operation("更新工具 toolId={} code={} name={} enabled={}", tool.getId().getValue(), tool.getCode(),
                tool.getName(), tool.isEnabled());
        return toResult(tool, toTagIndex(tags));
    }

    @Override
    public ToolResult findById(String id, String operatorId) {
        toolAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_DETAIL);
        return toResult(requireTool(id));
    }

    @Override
    public PageResult<ToolResult> page(Pageable pageable, String keyword, String category, String operatorId) {
        toolAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_PAGE);
        String normalizedCategory = category == null || category.isBlank() ? null : category.toUpperCase();
        PageResult<Tool> toolPage = toolQuery.findPage(pageable.getPage(), pageable.getSize(), keyword,
                normalizedCategory, false, null);
        Map<String, TagInfo> tagIndex = loadTagIndex(
                toolPage.getRecords().stream().flatMap(tool -> tool.getTagIds().stream()).distinct().toList());
        return new PageResult<>(toolPage.getRecords().stream().map(tool -> toResult(tool, tagIndex)).toList(),
                toolPage.getTotal(), toolPage.getPage(), toolPage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        toolAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_DELETE);
        Tool tool = requireTool(id);
        tool.assertDeletable(toolAuthorizationPort.isResourceGranted(operatorId, BUTTON_BUILTIN_DELETE));
        toolRepository.deleteById(tool.getId());
        domainLogger.operation("删除工具 toolId={} code={}", tool.getId().getValue(), tool.getCode());
    }

    private Tool requireTool(String id) {
        return toolRepository.findById(new ToolId(id)).orElseThrow(() -> new ToolNotFoundException(id));
    }

    private void ensureCodeUnique(String excludeId, String code) {
        if (toolRepository.existsByCode(code, excludeId)) {
            throw new ToolCodeDuplicateException(code);
        }
    }

    private ToolCategory parseCategory(String category) {
        if (category == null || category.isBlank()) {
            return ToolCategory.ENCODING;
        }
        return ToolCategory.valueOf(category.toUpperCase());
    }

    private List<TagInfo> resolveRequiredTags(List<String> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return List.of();
        }
        List<TagInfo> tags = tagQueryPort.findByIds(tagIds);
        Set<String> found = tags.stream().map(TagInfo::getId).collect(Collectors.toSet());
        tagIds.stream().filter(tagId -> !found.contains(tagId)).findFirst()
                .ifPresent(tagId -> {
                    throw new ToolTagNotFoundException(tagId);
                });
        return tags;
    }

    private Map<String, TagInfo> loadTagIndex(List<String> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return Map.of();
        }
        return toTagIndex(tagQueryPort.findByIds(tagIds));
    }

    private Map<String, TagInfo> toTagIndex(List<TagInfo> tags) {
        // 标签可在多个工具间共享，索引遇到重复 id 时保留首个，避免 toMap 抛错。
        return tags.stream().collect(Collectors.toMap(TagInfo::getId, Function.identity(), (first, second) -> first));
    }

    private ToolResult toResult(Tool tool) {
        return toResult(tool, loadTagIndex(tool.getTagIds()));
    }

    private ToolResult toResult(Tool tool, Map<String, TagInfo> tagIndex) {
        List<TagInfo> tags = tool.getTagIds().stream().map(tagIndex::get).filter(Objects::nonNull).toList();
        return new ToolResult(tool.getId().getValue(), tool.getCode(), tool.getName(), tool.getDescription(),
                tool.getCategory().name(), tool.getIcon(), tool.isEnabled(), tool.getSortOrder(), tool.isBuiltIn(),
                tags);
    }

}
