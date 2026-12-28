package com.drizzlepal.domains.common.application.port;

/**
 * 内置实体删除守卫应用端口：保护内置实体免于被删除，权限通过 {@link RequirePermission} 注解在实现类上声明。
 */
public interface BuiltInEntityDeleteGuardAppPort extends ApplicationPort {

    /**
     * 校验内置实体删除权限。
     */
    void checkAccess();

}
