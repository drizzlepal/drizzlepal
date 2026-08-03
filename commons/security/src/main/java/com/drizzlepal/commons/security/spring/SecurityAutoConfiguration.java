package com.drizzlepal.commons.security.spring;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import com.drizzlepal.commons.security.AuthorizationHeaderProvider;
import com.drizzlepal.commons.security.CurrentAccessTokenProvider;

@AutoConfiguration
public class SecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(CurrentAccessTokenProvider.class)
    public CurrentAccessTokenProvider currentAccessTokenProvider(
            java.util.List<AuthorizationHeaderProvider> providers) {
        return () -> {
            for (AuthorizationHeaderProvider provider : providers) {
                String header = provider.getAuthorizationHeader();
                if (header != null && !header.isBlank()) {
                    return header;
                }
            }
            return null;
        };
    }

}
