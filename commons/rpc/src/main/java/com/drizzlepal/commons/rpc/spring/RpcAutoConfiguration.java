package com.drizzlepal.commons.rpc.spring;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import com.drizzlepal.commons.rpc.dubbo.DubboCurrentAccessTokenProvider;
import com.drizzlepal.commons.security.AuthorizationHeaderProvider;

@AutoConfiguration
public class RpcAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public DubboCurrentAccessTokenProvider dubboCurrentAccessTokenProvider() {
        return new DubboCurrentAccessTokenProvider();
    }

    @Bean
    public AuthorizationHeaderProvider dubboAuthorizationHeaderProvider(
            DubboCurrentAccessTokenProvider dubboCurrentAccessTokenProvider) {
        return dubboCurrentAccessTokenProvider;
    }

}
