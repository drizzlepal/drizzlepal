package com.drizzlepal.domains.schedule.infrastructure.api;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.api.service.AbstractApiService;
import com.drizzlepal.domains.schedule.api.service.ScheduleTagReferenceApiService;
import com.drizzlepal.domains.schedule.infrastructure.persistence.mapper.ScheduleTagMapper;

/**
 * schedule 域标签引用门面实现：统计/重映射 schedule_tag 中的标签引用。
 */
@Component
@DubboService
public class ScheduleTagReferenceApiServiceImpl extends AbstractApiService
        implements ScheduleTagReferenceApiService {

    private final ScheduleTagMapper scheduleTagMapper;

    public ScheduleTagReferenceApiServiceImpl(ScheduleTagMapper scheduleTagMapper) {
        this.scheduleTagMapper = scheduleTagMapper;
    }

    @Override
    public long countTagReferences(String tagId) {
        return scheduleTagMapper.countByTagId(tagId);
    }

    @Override
    public long remapTagReferences(String fromTagId, String toTagId) {
        return scheduleTagMapper.remapTagId(fromTagId, toTagId);
    }

}
