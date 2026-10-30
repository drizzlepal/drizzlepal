package com.drizzlepal.domains.schedule.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

public enum ScheduleStatusDomainEnum implements DomainEnum {

    /** 待处理。 */
    PENDING,
    /** 进行中。 */
    IN_PROGRESS,
    /** 已完成。 */
    COMPLETED,
    /** 已取消。 */
    CANCELLED

}
