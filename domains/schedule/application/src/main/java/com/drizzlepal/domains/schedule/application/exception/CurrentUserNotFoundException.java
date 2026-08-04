package com.drizzlepal.domains.schedule.application.exception;

import com.drizzlepal.domains.common.application.exception.ApplicationException;

/** 当前用户缺失异常。 */
public class CurrentUserNotFoundException extends ApplicationException {

    public CurrentUserNotFoundException() {
        super("当前用户不存在或访问令牌无效");
    }

}
