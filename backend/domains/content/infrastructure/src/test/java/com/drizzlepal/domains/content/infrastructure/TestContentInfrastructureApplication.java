package com.drizzlepal.domains.content.infrastructure;

import java.time.LocalDateTime;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.FilterType;

import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.CurrentAccessTokenProvider;
import com.drizzlepal.commons.security.JwtTokenCodec;
import com.drizzlepal.commons.security.TokenCodec;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.content.domain.port.TagQueryPortDomainPort;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.mockito.Mockito.mock;

@SpringBootConfiguration
@ComponentScan(basePackages = "com.drizzlepal.domains.content.infrastructure",
        excludeFilters = {
                @Filter(type = FilterType.ASSIGNABLE_TYPE,
                        classes = {
                                com.drizzlepal.domains.content.infrastructure.port.ContentTagQueryInfraPort.class }),
                @Filter(type = FilterType.REGEX, pattern = ".*controller\\.TestWebMvcApplication.*") })
@EnableAutoConfiguration(exclude = { org.apache.dubbo.spring.boot.autoconfigure.DubboAutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboListenerAutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboRelaxedBinding2AutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboTripleAutoConfiguration.class })
public class TestContentInfrastructureApplication {

    @Bean
    public TokenCodec tokenCodec() {
        return new JwtTokenCodec(new ObjectMapper(), "content-test-token-secret");
    }

    @Bean
    public CurrentAccessTokenProvider currentAccessTokenProvider(TokenCodec tokenCodec) {
        String token = tokenCodec.issue(new AccessToken("operator-1", "session-1", "tester", LocalDateTime.now(),
                LocalDateTime.now().plusHours(1)));
        return () -> "Bearer " + token;
    }

    @Bean
    public TagQueryPortDomainPort tagQueryPort() {
        return mock(TagQueryPortDomainPort.class);
    }

    /** 跨域授权门面 mock：授权断言属 auth 域行为，不在 content 域集成测试覆盖范围。 */
    @Bean
    public AuthRpcApi authApiService() {
        return mock(AuthRpcApi.class);
    }

}
