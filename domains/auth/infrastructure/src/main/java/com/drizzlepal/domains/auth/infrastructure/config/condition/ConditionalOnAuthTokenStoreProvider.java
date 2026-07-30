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

    boolean matchIfMissing() default false;

    Provider value();
}
