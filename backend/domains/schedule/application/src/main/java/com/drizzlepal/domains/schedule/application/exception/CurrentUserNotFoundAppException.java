package com.drizzlepal.domains.schedule.application.exception;

import com.drizzlepal.domains.common.application.exception.ApplicationException;

/** 当前用户缺失异常。 */
public class CurrentUserNotFoundAppException extends ApplicationException {

    /** 构造当前用户缺失异常。 */
    public CurrentUserNotFoundAppException() {
        super("当前用户不存在或访问令牌无效");
    }

}
