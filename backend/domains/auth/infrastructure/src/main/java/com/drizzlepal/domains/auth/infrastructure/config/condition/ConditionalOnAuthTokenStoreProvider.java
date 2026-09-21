package com.drizzlepal.domains.auth.infrastructure.config.condition;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.context.annotation.Conditional;

import com.drizzlepal.domains.auth.infrastructure.config.AuthProperties.TokenStore.Provider;

@Target({ ElementType.TYPE, ElementType.METHOD })
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Conditional(AuthTokenStoreProviderCondition.class)
public @interface ConditionalOnAuthTokenStoreProvider {

    /** 未匹配到提供者时是否放行。 @return 是否放行 */
    boolean matchIfMissing() default false;

    /** 令牌存储提供者类型。 @return 提供者类型 */
    Provider value();
}
