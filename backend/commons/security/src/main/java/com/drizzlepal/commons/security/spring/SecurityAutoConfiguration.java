package com.drizzlepal.commons.security.spring;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import com.drizzlepal.commons.security.AuthorizationHeaderProvider;
import com.drizzlepal.commons.security.CurrentAccessTokenProvider;
import com.drizzlepal.commons.security.JwtTokenCodec;
import com.drizzlepal.commons.security.TokenCodec;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.fasterxml.jackson.databind.ObjectMapper;

@AutoConfiguration
@EnableConfigurationProperties(TokenProperties.class)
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

    @Bean
    @ConditionalOnMissingBean(TokenCodec.class)
    public TokenCodec tokenCodec(ObjectMapper objectMapper, TokenProperties tokenProperties) {
        return new JwtTokenCodec(objectMapper, tokenProperties.getTokenSecret());
    }

    @Bean
    public TokenContextProvider tokenContextProvider(CurrentAccessTokenProvider currentAccessTokenProvider,
            TokenCodec tokenCodec) {
        return new TokenContextProvider(currentAccessTokenProvider, tokenCodec);
    }

}
