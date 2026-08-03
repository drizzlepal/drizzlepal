package com.drizzlepal.commons.filter.auth;

import java.util.Optional;

/**
 * 当前认证信息提供器：面向业务代码提供统一入口，读取当前请求/调用链关联的认证信息。
 */
public interface CurrentAuthenticationProvider {

    /** 读取当前认证信息，不存在时返回空。 */
    Optional<CurrentAuthentication> getCurrentAuthentication();

    /** 读取当前认证信息，不存在时抛异常。 */
    default CurrentAuthentication requireCurrentAuthentication() {
        return getCurrentAuthentication()
                .orElseThrow(() -> new IllegalStateException("Current authentication not found"));
    }

}
