package com.drizzlepal.domains.schedule.infrastructure.api;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.schedule.api.ScheduleTagReferenceRpcApi;
import com.drizzlepal.domains.schedule.infrastructure.persistence.mapper.ScheduleTagInfraMapper;

/**
 * schedule 域标签引用门面实现：统计/重映射 schedule_tag 中的标签引用。
 */
@Component
@DubboService
public class ScheduleTagReferenceInfraApi implements ScheduleTagReferenceRpcApi, InfrastructureApi {

    /**
     * 日程标签关联数据访问映射器。
     */
    private final ScheduleTagInfraMapper scheduleTagMapper;

    /** 构造schedule 域标签引用门面实现：统计/重映射 schedule_tag 中的标签引用。 */
    public ScheduleTagReferenceInfraApi(ScheduleTagInfraMapper scheduleTagMapper) {
        this.scheduleTagMapper = scheduleTagMapper;
    }

    @Override
    @TraceLog
    @RequirePermission("api.admin.tag-metadata.read")
    public long countTagReferences(String tagId) {
        return scheduleTagMapper.countByTagId(tagId);
    }

    @Override
    @TraceLog
    @RequirePermission("api.admin.tags.update")
    public long remapTagReferences(String fromTagId, String toTagId) {
        return scheduleTagMapper.remapTagId(fromTagId, toTagId);
    }

}
