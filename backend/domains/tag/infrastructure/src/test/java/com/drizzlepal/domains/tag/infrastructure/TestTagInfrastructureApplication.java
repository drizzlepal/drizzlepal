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
import com.drizzlepal.domains.tag.application.port.TagAuthorizationAppPort;
import com.drizzlepal.domains.tag.application.port.TagReferenceAppPort;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryInfraMapper;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Set;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyString;

@SpringBootConfiguration
@ComponentScan(basePackages = "com.drizzlepal.domains.tag.infrastructure", excludeFilters = {
        @Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = { com.drizzlepal.domains.tag.infrastructure.controller.TestWebMvcApplication.class }),
        @Filter(type = FilterType.REGEX,
                pattern = { "com\\.drizzlepal\\.domains\\.tag\\.infrastructure\\.config\\.SpringDocLogPrintTest.*",
                        "com\\.drizzlepal\\.domains\\.tag\\.infrastructure\\.config\\.SpringDocDisabledLogTest.*",
                        "com\\.drizzlepal\\.domains\\.tag\\.infrastructure\\.config\\.SpringDocGroupRouteLogTest.*" }),
        @Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = { com.drizzlepal.domains.tag.infrastructure.port.AuthTagAuthorizationInfraPort.class,
                        com.drizzlepal.domains.tag.infrastructure.port.TagReferenceInfraPort.class }) })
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
    public TagAuthorizationAppPort tagAuthorizationPort() {
        return mock(TagAuthorizationAppPort.class);
    }

    @Bean
    public TagReferenceAppPort tagReferencePort() {
        TagReferenceAppPort port = mock(TagReferenceAppPort.class);
        when(port.count(anyString())).thenReturn(0L);
        when(port.remap(anyString(), anyString())).thenReturn(0L);
        return port;
    }

    @MockBean
    public TagCategoryInfraMapper tagCategoryInfraMapper() {
        TagCategoryInfraMapper mapper = mock(TagCategoryInfraMapper.class);
        when(mapper.selectDescendantCategoryIds(anyString())).thenReturn(Set.of("test-category"));
        return mapper;
    }

}
