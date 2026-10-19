package com.drizzlepal.domains.tool.application;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.tool.application.authorization.ToolAuthorizationPort;
import com.drizzlepal.domains.tool.application.port.ToolExecutionPort;
import com.drizzlepal.domains.tool.application.query.ToolQuery;
import com.drizzlepal.domains.tool.application.result.ToolResult;
import com.drizzlepal.domains.tool.domain.exception.ToolNotFoundException;
import com.drizzlepal.domains.tool.domain.model.aggregate.Tool;
import com.drizzlepal.domains.tool.domain.model.valueobject.TagCategoryNode;
import com.drizzlepal.domains.tool.domain.model.valueobject.TagInfo;
import com.drizzlepal.domains.tool.domain.port.TagQueryPort;

/** 工具用户侧应用服务实现。 */
public class ToolServiceImpl extends AbstractApplicationService implements ToolService {

    private static final String RESOURCE_PAGE = "api.tools.page";

    private static final String RESOURCE_EXECUTE = "api.tools.execute";

    private final ToolQuery toolQuery;

    private final ToolExecutionPort toolExecutionPort;

    private final TagQueryPort tagQueryPort;

    private final ToolAuthorizationPort toolAuthorizationPort;

    /**
     * 构造工具用户侧应用服务。
     *
     * @param toolQuery
     *        工具读侧
     * @param toolExecutionPort
     *        工具执行端口
     * @param tagQueryPort
     *        标签查询端口
     * @param toolAuthorizationPort
     *        工具授权端口
     */
    public ToolServiceImpl(ToolQuery toolQuery, ToolExecutionPort toolExecutionPort, TagQueryPort tagQueryPort,
            ToolAuthorizationPort toolAuthorizationPort) {
        this.toolQuery = toolQuery;
        this.toolExecutionPort = toolExecutionPort;
        this.tagQueryPort = tagQueryPort;
        this.toolAuthorizationPort = toolAuthorizationPort;
    }

    @Override
    public PageResult<ToolResult> page(Pageable pageable, String keyword, String category, List<String> tagIds,
            String operatorId) {
        toolAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_PAGE);
        String normalizedCategory = normalizeCategory(category);
        PageResult<Tool> toolPage = toolQuery.findPage(pageable.getPage(), pageable.getSize(), keyword,
                normalizedCategory, true, tagIds);
        Map<String, TagInfo> tagIndex = loadTagIndex(
                toolPage.getRecords().stream().flatMap(tool -> tool.getTagIds().stream()).distinct().toList());
        return new PageResult<>(toolPage.getRecords().stream().map(tool -> toResult(tool, tagIndex)).toList(),
                toolPage.getTotal(), toolPage.getPage(), toolPage.getSize());
    }

    @Override
    public ToolResult findByCode(String code, String operatorId) {
        toolAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_PAGE);
        Tool tool = toolQuery.findPage(1, 500, code, null, true, null).getRecords().stream()
                .filter(item -> item.getCode().equals(code)).findFirst()
                .orElseThrow(() -> new ToolNotFoundException(code));
        return toResult(tool);
    }

    @Override
    public Map<String, Object> execute(String code, Map<String, Object> params, String operatorId) {
        toolAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_EXECUTE);
        return toolExecutionPort.execute(code, params);
    }

    @Override
    public List<TagCategoryNode> getTagTree() {
        return tagQueryPort.findTagTree();
    }

    private String normalizeCategory(String category) {
        if (category == null || category.isBlank()) {
            return null;
        }
        return category.toUpperCase();
    }

    private Map<String, TagInfo> loadTagIndex(List<String> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return Map.of();
        }
        // 标签可在多个工具间共享，索引遇到重复 id 时保留首个，避免 toMap 抛错。
        return tagQueryPort.findByIds(tagIds).stream()
                .collect(Collectors.toMap(TagInfo::getId, Function.identity(), (first, second) -> first));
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
