package com.drizzlepal.domains.tag.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.api.AuthTagReferenceRpcApi;
import com.drizzlepal.domains.content.api.ContentTagReferenceRpcApi;
import com.drizzlepal.domains.schedule.api.ScheduleTagReferenceRpcApi;
import com.drizzlepal.domains.tag.application.port.TagReferenceAppPort;
import com.drizzlepal.domains.tool.api.ToolTagReferenceRpcApi;

/**
 * 标签跨域引用端口实现：聚合 auth（资源/组织/设置/数据权限）、content、schedule、tool 四个引用域的 引用计数与重映射。各域经
 * Dubbo 门面暴露，单体下同进程注入；注入用 @Lazy 避免单体下 auth 的 DataPermissionPolicyInfraMapper 等
 * bean 初始化顺序问题。
 */
@Component
public class TagReferenceInfraPort implements TagReferenceAppPort, InfrastructurePort {

    /**
     * auth 域标签引用门面。
     */
    private final AuthTagReferenceRpcApi authTagReferenceApiService;

    /**
     * content 域标签引用门面。
     */
    private final ContentTagReferenceRpcApi contentTagReferenceApiService;

    /**
     * schedule 域标签引用门面。
     */
    private final ScheduleTagReferenceRpcApi scheduleTagReferenceApiService;

    /**
     * tool 域标签引用门面。
     */
    private final ToolTagReferenceRpcApi toolTagReferenceApiService;

    /**
     * 构造标签跨域引用端口实现。
     *
     * @param authTagReferenceApiService
     *        auth 域标签引用门面
     * @param contentTagReferenceApiService
     *        content 域标签引用门面
     * @param scheduleTagReferenceApiService
     *        schedule 域标签引用门面
     * @param toolTagReferenceApiService
     *        tool 域标签引用门面
     */
    public TagReferenceInfraPort(@Lazy AuthTagReferenceRpcApi authTagReferenceApiService,
            @Lazy ContentTagReferenceRpcApi contentTagReferenceApiService,
            @Lazy ScheduleTagReferenceRpcApi scheduleTagReferenceApiService,
            @Lazy ToolTagReferenceRpcApi toolTagReferenceApiService) {
        this.authTagReferenceApiService = authTagReferenceApiService;
        this.contentTagReferenceApiService = contentTagReferenceApiService;
        this.scheduleTagReferenceApiService = scheduleTagReferenceApiService;
        this.toolTagReferenceApiService = toolTagReferenceApiService;
    }

    @Override
    public long count(String tagId) {
        long count = 0;
        if (authTagReferenceApiService != null) {
            count += authTagReferenceApiService.countTagReferences(tagId).getTotal();
        }
        if (contentTagReferenceApiService != null) {
            count += contentTagReferenceApiService.countTagReferences(tagId);
        }
        if (scheduleTagReferenceApiService != null) {
            count += scheduleTagReferenceApiService.countTagReferences(tagId);
        }
        if (toolTagReferenceApiService != null) {
            count += toolTagReferenceApiService.countTagReferences(tagId);
        }
        return count;
    }

    @Override
    public long remap(String fromTagId, String toTagId) {
        long remapped = 0;
        if (authTagReferenceApiService != null) {
            remapped += authTagReferenceApiService.remapTagReferences(fromTagId, toTagId);
        }
        if (contentTagReferenceApiService != null) {
            remapped += contentTagReferenceApiService.remapTagReferences(fromTagId, toTagId);
        }
        if (scheduleTagReferenceApiService != null) {
            remapped += scheduleTagReferenceApiService.remapTagReferences(fromTagId, toTagId);
        }
        if (toolTagReferenceApiService != null) {
            remapped += toolTagReferenceApiService.remapTagReferences(fromTagId, toTagId);
        }
        return remapped;
    }

}
