package com.drizzlepal.domains.tag.infrastructure.reference;

import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.api.service.AuthTagReferenceApiService;
import com.drizzlepal.domains.content.api.service.ContentTagReferenceApiService;
import com.drizzlepal.domains.schedule.api.service.ScheduleTagReferenceApiService;
import com.drizzlepal.domains.tag.application.port.TagReferencePort;

/**
 * 标签跨域引用端口实现：聚合 auth（资源/组织/设置/数据权限）、content、schedule 三个引用域的
 * 引用计数与重映射。各域经 Dubbo 门面暴露，单体下同进程注入；注入用 @Lazy 避免单体下
 * auth 的 DataPermissionPolicyMapper 等 bean 初始化顺序问题。
 */
@Component
public class TagReferencePortImpl implements TagReferencePort {

    private final AuthTagReferenceApiService authTagReferenceApiService;

    private final ContentTagReferenceApiService contentTagReferenceApiService;

    private final ScheduleTagReferenceApiService scheduleTagReferenceApiService;

    /**
     * 构造标签跨域引用端口实现。
     *
     * @param authTagReferenceApiService
     *        auth 域标签引用门面
     * @param contentTagReferenceApiService
     *        content 域标签引用门面
     * @param scheduleTagReferenceApiService
     *        schedule 域标签引用门面
     */
    public TagReferencePortImpl(@Lazy AuthTagReferenceApiService authTagReferenceApiService,
            @Lazy ContentTagReferenceApiService contentTagReferenceApiService,
            @Lazy ScheduleTagReferenceApiService scheduleTagReferenceApiService) {
        this.authTagReferenceApiService = authTagReferenceApiService;
        this.contentTagReferenceApiService = contentTagReferenceApiService;
        this.scheduleTagReferenceApiService = scheduleTagReferenceApiService;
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
        return remapped;
    }

}
