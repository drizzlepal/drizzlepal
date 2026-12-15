package com.drizzlepal.domains.content.application.port;

import com.drizzlepal.domains.common.application.port.ApplicationPort;

/**
 * 匿名公开只读守卫端口：校验匿名访客主体是否仍持有公开只读资源权限。
 *
 * <p>
 * 公开只读的权限主体固定为匿名访客（{@code anonymous.user}），与调用方身份无关，
 * 因此不能直接以当前登录用户作为校验主体；实现方通过固定主体的权限注解完成校验。
 * </p>
 */
public interface AnonymousReadGuardAppPort extends ApplicationPort {

    /**
     * 校验匿名访客是否持有公开只读资源权限，无权限时抛出权限拒绝异常。
     */
    void checkAccess();

}
