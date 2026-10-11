package com.drizzlepal.domains.tag.infrastructure;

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
import com.drizzlepal.domains.tag.application.authorization.TagAuthorizationPort;
import com.drizzlepal.domains.tag.application.port.TagReferencePort;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyString;

@SpringBootConfiguration
@ComponentScan(basePackages = "com.drizzlepal.domains.tag.infrastructure", excludeFilters = {
        @Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = { com.drizzlepal.domains.tag.infrastructure.controller.TestWebMvcApplication.class }),
        @Filter(type = FilterType.REGEX, pattern = {
                "com\\.drizzlepal\\.domains\\.tag\\.infrastructure\\.config\\.SpringDocLogPrintTest.*",
                "com\\.drizzlepal\\.domains\\.tag\\.infrastructure\\.config\\.SpringDocDisabledLogTest.*",
                "com\\.drizzlepal\\.domains\\.tag\\.infrastructure\\.config\\.SpringDocGroupRouteLogTest.*" }),
        @Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = { com.drizzlepal.domains.tag.infrastructure.authorization.AuthTagAuthorizationPort.class,
                        com.drizzlepal.domains.tag.infrastructure.reference.TagReferencePortImpl.class }) })
@EnableAutoConfiguration(exclude = { org.apache.dubbo.spring.boot.autoconfigure.DubboAutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboListenerAutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboRelaxedBinding2AutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboTripleAutoConfiguration.class, })
public class TestTagInfrastructureApplication {

    @Bean
    public TokenCodec tokenCodec() {
        return new JwtTokenCodec(new ObjectMapper(), "tag-test-token-secret");
    }

    @Bean
    public CurrentAccessTokenProvider currentAccessTokenProvider(TokenCodec tokenCodec) {
        String token = tokenCodec.issue(new AccessToken("operator-1", "session-1", "tester", LocalDateTime.now(),
                LocalDateTime.now().plusHours(1)));
        return () -> "Bearer " + token;
    }

    @Bean
    public TagAuthorizationPort tagAuthorizationPort() {
        return mock(TagAuthorizationPort.class);
    }

    @Bean
    public TagReferencePort tagReferencePort() {
        TagReferencePort port = mock(TagReferencePort.class);
        when(port.count(anyString())).thenReturn(0L);
        when(port.remap(anyString(), anyString())).thenReturn(0L);
        return port;
    }

}
