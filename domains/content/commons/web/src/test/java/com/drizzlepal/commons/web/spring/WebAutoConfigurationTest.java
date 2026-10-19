package com.drizzlepal.commons.web.spring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

import com.drizzlepal.commons.security.AuthorizationHeaderProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.commons.web.ServletCurrentAccessTokenProvider;

class WebAutoConfigurationTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(WebAutoConfiguration.class));

    @Test
    void registersSingleAuthorizationHeaderProvider() {
        contextRunner.run(context -> {
            ServletCurrentAccessTokenProvider provider = context.getBean(ServletCurrentAccessTokenProvider.class);
            TestIo.input("bean", "ServletCurrentAccessTokenProvider");
            TestIo.output("authorizationProviderCount",
                    context.getBeansOfType(AuthorizationHeaderProvider.class).size());
            assertNotNull(provider);
            assertEquals(1, context.getBeansOfType(AuthorizationHeaderProvider.class).size());
            assertSame(provider, context.getBean(AuthorizationHeaderProvider.class));
        });
    }

}
