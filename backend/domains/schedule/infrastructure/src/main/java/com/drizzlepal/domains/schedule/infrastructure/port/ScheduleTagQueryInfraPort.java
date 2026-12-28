package com.drizzlepal.domains.schedule.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.List;

import jakarta.annotation.Resource;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.schedule.domain.model.valueobject.TagCategoryNodeDomainValueObj;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.schedule.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.tag.api.TagRpcApi;
import com.drizzlepal.domains.tag.api.command.GetTagCategoryTagTreeRpcApiCommand;
import com.drizzlepal.domains.tag.api.result.TagCategoryTagTreeNodeRpcApiResult;

@Component
public class ScheduleTagQueryInfraPort implements TagQueryPortDomainPort, InfrastructurePort {

    /** 日程域标签树只挂日程相关类别（tag seed: cat-schedule），排除系统内置/权限/内容类。 */
    private static final List<String> SCHEDULE_TAG_CATEGORY_IDS = List.of("cat-schedule");

    /**
     * 标签RPC调用门面
     */
    @Resource
    private TagRpcApi tagApiService;

    @Override
    public List<TagInfoDomainValueObj> findByIds(List<String> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return List.of();
        }
        // 跨域标签元数据读取：不需要操作者语义，按 id 批量返回标签名称/颜色/类别等展示信息，
        // 供内容域公开列表等场景使用；调用方已在自己的聚合层判定读权。
        return tagApiService.getTagMetadataByIds(tagIds).stream().map(tag -> new TagInfoDomainValueObj(tag.getId(),
                tag.getName(), tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList();
    }

    @Override
    public List<TagCategoryNodeDomainValueObj> findTagTree() {
        return tagApiService.getTagCategoryTagTree(new GetTagCategoryTagTreeRpcApiCommand(SCHEDULE_TAG_CATEGORY_IDS))
                .stream().map(this::toTagCategoryNode).toList();
    }

    private TagCategoryNodeDomainValueObj toTagCategoryNode(TagCategoryTagTreeNodeRpcApiResult node) {
        return new TagCategoryNodeDomainValueObj(node.getId(), node.getName(), node.getParentId(), node.getSort(),
                node.getDescription(), node.getChildren().stream().map(this::toTagCategoryNode).toList(),
                node.getTags().stream().map(tag -> new TagInfoDomainValueObj(tag.getId(), tag.getName(),
                        tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList());
    }

}
