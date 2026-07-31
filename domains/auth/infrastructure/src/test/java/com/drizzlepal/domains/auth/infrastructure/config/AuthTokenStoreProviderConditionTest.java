package com.drizzlepal.domains.auth.infrastructure.config;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.env.Environment;
import org.springframework.core.type.AnnotatedTypeMetadata;

import com.drizzlepal.domains.auth.infrastructure.config.AuthProperties.TokenStore.Provider;
import com.drizzlepal.domains.auth.infrastructure.config.condition.AuthTokenStoreProviderCondition;
import com.drizzlepal.domains.auth.infrastructure.config.condition.ConditionalOnAuthTokenStoreProvider;
import com.drizzlepal.commons.test.TestIo;

@ExtendWith(MockitoExtension.class)
class AuthTokenStoreProviderConditionTest {

    @Mock
    private ConditionContext context;

    @Mock
    private AnnotatedTypeMetadata metadata;

    @Mock
    private Environment environment;

    private AuthTokenStoreProviderCondition condition;

    @BeforeEach
    void setUp() {
        condition = new AuthTokenStoreProviderCondition();
    }

    @Test
    void matches_shouldReturnTrueWhenProviderIsDbAndPropertyIsDb() {
        Map<String, Object> attributes = Map.of("value", Provider.DB, "matchIfMissing", false);
        org.mockito.Mockito.lenient()
                .when(metadata.getAnnotationAttributes(ConditionalOnAuthTokenStoreProvider.class.getName()))
                .thenReturn(attributes);
        org.mockito.Mockito.when(environment.getProperty("drizzlepal.auth.tokenStore.provider")).thenReturn("DB");
        org.mockito.Mockito.when(context.getEnvironment()).thenReturn(environment);

        TestIo.input("provider", "DB");
        TestIo.input("matchIfMissing", false);
        TestIo.output("matches", condition.matches(context, metadata));
        assertTrue(condition.matches(context, metadata));
    }

    @Test
    void matches_shouldReturnFalseWhenProviderIsDbAndPropertyIsRedis() {
        Map<String, Object> attributes = Map.of("value", Provider.DB, "matchIfMissing", false);
        org.mockito.Mockito.lenient()
                .when(metadata.getAnnotationAttributes(ConditionalOnAuthTokenStoreProvider.class.getName()))
                .thenReturn(attributes);
        org.mockito.Mockito.when(environment.getProperty("drizzlepal.auth.tokenStore.provider")).thenReturn("REDIS");
        org.mockito.Mockito.when(context.getEnvironment()).thenReturn(environment);

        TestIo.input("provider", "REDIS");
        TestIo.input("matchIfMissing", false);
        TestIo.output("matches", condition.matches(context, metadata));
        assertFalse(condition.matches(context, metadata));
    }

    @Test
    void matches_shouldReturnTrueWhenMatchIfMissingAndPropertyIsNotSet() {
        Map<String, Object> attributes = Map.of("value", Provider.DB, "matchIfMissing", true);
        org.mockito.Mockito.lenient()
                .when(metadata.getAnnotationAttributes(ConditionalOnAuthTokenStoreProvider.class.getName()))
                .thenReturn(attributes);
        org.mockito.Mockito.when(environment.getProperty("drizzlepal.auth.tokenStore.provider")).thenReturn(null);
        org.mockito.Mockito.when(context.getEnvironment()).thenReturn(environment);

        TestIo.input("provider", (Object) null);
        TestIo.input("matchIfMissing", true);
        TestIo.output("matches", condition.matches(context, metadata));
        assertTrue(condition.matches(context, metadata));
    }

    @Test
    void matches_shouldReturnFalseWhenMatchIfMissingAndPropertyIsRedis() {
        Map<String, Object> attributes = Map.of("value", Provider.DB, "matchIfMissing", true);
        org.mockito.Mockito.lenient()
                .when(metadata.getAnnotationAttributes(ConditionalOnAuthTokenStoreProvider.class.getName()))
                .thenReturn(attributes);
        org.mockito.Mockito.when(environment.getProperty("drizzlepal.auth.tokenStore.provider")).thenReturn("REDIS");
        org.mockito.Mockito.when(context.getEnvironment()).thenReturn(environment);

        TestIo.input("provider", "REDIS");
        TestIo.input("matchIfMissing", true);
        TestIo.output("matches", condition.matches(context, metadata));
        assertFalse(condition.matches(context, metadata));
    }

    @Test
    void matches_shouldReturnFalseWhenMetadataHasNoAttributes() {
        org.mockito.Mockito.when(metadata.getAnnotationAttributes(ConditionalOnAuthTokenStoreProvider.class.getName()))
                .thenReturn(null);

        TestIo.input("annotationAttributes", (Object) null);
        TestIo.output("matches", condition.matches(context, metadata));
        assertFalse(condition.matches(context, metadata));
    }

}
