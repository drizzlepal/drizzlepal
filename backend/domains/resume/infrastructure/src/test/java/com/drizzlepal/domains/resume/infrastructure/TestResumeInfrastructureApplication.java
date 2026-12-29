package com.drizzlepal.domains.resume.infrastructure;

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
import com.drizzlepal.domains.common.domain.port.ObjectStoragePortDomainPort;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.mockito.Mockito.mock;

@SpringBootConfiguration
@ComponentScan(basePackages = "com.drizzlepal.domains.resume.infrastructure",
        excludeFilters = { @Filter(type = FilterType.REGEX, pattern = ".*controller\\.TestWebMvcApplication.*") })
@EnableAutoConfiguration(exclude = { org.apache.dubbo.spring.boot.autoconfigure.DubboAutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboListenerAutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboRelaxedBinding2AutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboTripleAutoConfiguration.class })
public class TestResumeInfrastructureApplication {

    @Bean
    public TokenCodec tokenCodec() {
        return new JwtTokenCodec(new ObjectMapper(), "resume-test-token-secret");
    }

    @Bean
    public CurrentAccessTokenProvider currentAccessTokenProvider(TokenCodec tokenCodec) {
        String token = tokenCodec.issue(new AccessToken("operator-1", "session-1", "tester", LocalDateTime.now(),
                LocalDateTime.now().plusHours(1)));
        return () -> "Bearer " + token;
    }

    /**
     * 测试上下文没有真实对象存储：resumeService 装配依赖 ObjectStoragePortDomainPort，
     * 统一注入 Mockito 桩，避免各集成测试类重复声明 @MockitoBean。
     */
    @Bean
    public ObjectStoragePortDomainPort objectStoragePortDomainPort() {
        return mock(ObjectStoragePortDomainPort.class);
    }

}
