package com.drizzlepal.domains.schedule.infrastructure;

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
import com.drizzlepal.domains.schedule.domain.port.TagQueryPortDomainPort;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.mockito.Mockito.mock;

@SpringBootConfiguration
@ComponentScan(basePackages = "com.drizzlepal.domains.schedule.infrastructure", excludeFilters = {
        @Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = { com.drizzlepal.domains.schedule.infrastructure.controller.TestWebMvcApplication.class }),
        @Filter(type = FilterType.REGEX,
                pattern = "com\\.drizzlepal\\.domains\\.schedule\\.infrastructure\\.config\\.SpringDocLogPrintTest.*"),
        @Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = { com.drizzlepal.domains.schedule.infrastructure.port.ScheduleTagQueryInfraPort.class }),
        @Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = {
                        com.drizzlepal.domains.schedule.infrastructure.port.AuthScheduleAuthorizationInfraPort.class }) })
@EnableAutoConfiguration(exclude = { org.apache.dubbo.spring.boot.autoconfigure.DubboAutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboListenerAutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboRelaxedBinding2AutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboTripleAutoConfiguration.class, })
public class TestScheduleInfrastructureApplication {

    @Bean
    public TokenCodec tokenCodec() {
        return new JwtTokenCodec(new ObjectMapper(), "schedule-test-token-secret");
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

    @Bean
    public com.drizzlepal.domains.schedule.application.port.ScheduleAuthorizationAppPort scheduleAuthorizationPort() {
        return mock(com.drizzlepal.domains.schedule.application.port.ScheduleAuthorizationAppPort.class);
    }
}
