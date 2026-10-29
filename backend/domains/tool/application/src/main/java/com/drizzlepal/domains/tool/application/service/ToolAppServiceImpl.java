package com.drizzlepal.domains.tool.application.service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.tool.application.dto.ToolAppDto;
import com.drizzlepal.domains.tool.application.port.ToolAuthorizationAppPort;
import com.drizzlepal.domains.tool.application.port.ToolExecutionAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolNotFoundException;
import com.drizzlepal.domains.tool.domain.model.aggregate.Tool;
import com.drizzlepal.domains.tool.domain.model.valueobject.TagCategoryNode;
import com.drizzlepal.domains.tool.domain.model.valueobject.TagInfo;
import com.drizzlepal.domains.tool.domain.port.TagQueryPort;
import com.drizzlepal.domains.tool.domain.repository.ToolRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 工具用户侧应用服务实现。 */
public class ToolAppServiceImpl implements ToolAppService, ApplicationService {

    private static final String RESOURCE_PAGE = "api.tools.page";

    private static final String RESOURCE_EXECUTE = "api.tools.execute";

    private final ToolRepository toolRepository;

    private final ToolExecutionAppPort toolExecutionPort;

    private final TagQueryPort tagQueryPort;

    private final ToolAuthorizationAppPort toolAuthorizationPort;

    public ToolAppServiceImpl(ToolRepository toolRepository, ToolExecutionAppPort toolExecutionPort,
            TagQueryPort tagQueryPort, ToolAuthorizationAppPort toolAuthorizationPort) {
        this.toolRepository = toolRepository;
        this.toolExecutionPort = toolExecutionPort;
        this.tagQueryPort = tagQueryPort;
        this.toolAuthorizationPort = toolAuthorizationPort;
    }

    @Override
    public PageResult<ToolAppDto> page(Pageable pageable, String keyword, String category, List<String> tagIds,
            String operatorId) {
        toolAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_PAGE);
        String normalizedCategory = normalizeCategory(category);
        PageResult<Tool> toolPage = toolRepository.findPage(pageable.getPage(), pageable.getSize(), keyword,
                normalizedCategory, true, tagIds);
        Map<String, TagInfo> tagIndex = loadTagIndex(
                toolPage.getRecords().stream().flatMap(tool -> tool.getTagIds().stream()).distinct().toList());
        return new PageResult<>(toolPage.getRecords().stream().map(tool -> toResult(tool, tagIndex)).toList(),
                toolPage.getTotal(), toolPage.getPage(), toolPage.getSize());
    }

    @Override
    public ToolAppDto findByCode(String code, String operatorId) {
        toolAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_PAGE);
        Tool tool = toolRepository.findPage(1, 500, code, null, true, null).getRecords().stream()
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

    private ToolAppDto toResult(Tool tool) {
        return toResult(tool, loadTagIndex(tool.getTagIds()));
    }

    private ToolAppDto toResult(Tool tool, Map<String, TagInfo> tagIndex) {
        List<TagInfo> tags = tool.getTagIds().stream().map(tagIndex::get).filter(Objects::nonNull).toList();
        return new ToolAppDto(tool.getId().getValue(), tool.getCode(), tool.getName(), tool.getDescription(),
                tool.getCategory().name(), tool.getIcon(), tool.isEnabled(), tool.getSortOrder(), tool.isBuiltIn(),
                tags);
    }

}
