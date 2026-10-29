package com.drizzlepal.domains.auth.infrastructure.config;

import java.util.Map;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;

public class AuthTokenStoreProviderCondition implements Condition {

    private static final String PROVIDER_KEY = "drizzlepal.auth.tokenStore.provider";

    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        Map<String, Object> attributes = metadata
                .getAnnotationAttributes(ConditionalOnAuthTokenStoreProvider.class.getName());
        if (attributes == null) {
            return false;
        }
        Provider expected = (Provider) attributes.get("value");
        boolean matchIfMissing = (boolean) attributes.get("matchIfMissing");
        String configured = context.getEnvironment().getProperty(PROVIDER_KEY);
        if (configured == null || configured.isBlank()) {
            return matchIfMissing && expected == Provider.DB;
        }
        return expected == Provider.valueOf(configured.trim().toUpperCase());
    }
}
