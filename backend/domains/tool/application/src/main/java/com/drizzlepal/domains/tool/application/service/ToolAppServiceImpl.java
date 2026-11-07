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
import com.drizzlepal.domains.tool.domain.exception.ToolNotFoundExceptionDomainException;
import com.drizzlepal.domains.tool.domain.model.aggregate.ToolDomainAggregate;
import com.drizzlepal.domains.tool.domain.model.valueobject.TagCategoryNodeDomainValueObj;
import com.drizzlepal.domains.tool.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.tool.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.tool.domain.repository.ToolRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 工具用户侧应用服务实现。 */
public class ToolAppServiceImpl implements ToolAppService, ApplicationService {

    /**
     * 工具分页资源权限编码
     */
    private static final String RESOURCE_PAGE = "api.tools.page";

    /**
     * 工具执行资源权限编码
     */
    private static final String RESOURCE_EXECUTE = "api.tools.execute";

    /**
     * 工具仓储
     */
    private final ToolRepositoryDomainRepository toolRepository;

    /**
     * 工具执行端口
     */
    private final ToolExecutionAppPort toolExecutionPort;

    /**
     * 标签查询端口
     */
    private final TagQueryPortDomainPort tagQueryPort;

    /**
     * 工具授权应用端口
     */
    private final ToolAuthorizationAppPort toolAuthorizationPort;

    /**
     * 构造工具用户侧应用服务实现。
     *
     * @param toolRepository     工具仓储
     * @param toolExecutionPort   工具执行端口
     * @param tagQueryPort       标签查询端口
     * @param toolAuthorizationPort 工具授权应用端口
     */
    public ToolAppServiceImpl(ToolRepositoryDomainRepository toolRepository, ToolExecutionAppPort toolExecutionPort,
            TagQueryPortDomainPort tagQueryPort, ToolAuthorizationAppPort toolAuthorizationPort) {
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
        PageResult<ToolDomainAggregate> toolPage = toolRepository.findPage(pageable.getPage(), pageable.getSize(),
                keyword, normalizedCategory, true, tagIds);
        Map<String, TagInfoDomainValueObj> tagIndex = loadTagIndex(
                toolPage.getRecords().stream().flatMap(tool -> tool.getTagIds().stream()).distinct().toList());
        return new PageResult<>(toolPage.getRecords().stream().map(tool -> toResult(tool, tagIndex)).toList(),
                toolPage.getTotal(), toolPage.getPage(), toolPage.getSize());
    }

    @Override
    public ToolAppDto findByCode(String code, String operatorId) {
        toolAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_PAGE);
        ToolDomainAggregate tool = toolRepository.findPage(1, 500, code, null, true, null).getRecords().stream()
                .filter(item -> item.getCode().equals(code)).findFirst()
                .orElseThrow(() -> new ToolNotFoundExceptionDomainException(code));
        return toResult(tool);
    }

    @Override
    public Map<String, Object> execute(String code, Map<String, Object> params, String operatorId) {
        toolAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_EXECUTE);
        return toolExecutionPort.execute(code, params);
    }

    @Override
    public List<TagCategoryNodeDomainValueObj> getTagTree() {
        return tagQueryPort.findTagTree();
    }

    private String normalizeCategory(String category) {
        if (category == null || category.isBlank()) {
            return null;
        }
        return category.toUpperCase();
    }

    private Map<String, TagInfoDomainValueObj> loadTagIndex(List<String> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return Map.of();
        }
        // 标签可在多个工具间共享，索引遇到重复 id 时保留首个，避免 toMap 抛错。
        return tagQueryPort.findByIds(tagIds).stream()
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
