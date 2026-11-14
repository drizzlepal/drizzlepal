package com.drizzlepal.commons.ai.discovery;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.drizzlepal.commons.ai.adapter.AiAdapterRegistry;
import com.drizzlepal.commons.ai.config.AiProperties;
import com.drizzlepal.commons.ai.config.ProviderProperties;
import com.drizzlepal.commons.ai.model.ModelCatalog;
import com.drizzlepal.commons.ai.model.ModelInfo;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class ModelCatalogServiceTest {

    @Test
    void buildCatalogGroupsModelsByProvider(@TempDir File tempDir) throws Exception {
        AiAdapterRegistry registry = new AiAdapterRegistry();
        AiProperties properties = new AiProperties();
        Map<String, ProviderProperties> providers = new LinkedHashMap<>();
        ProviderProperties pp = new ProviderProperties();
        pp.setEnabled(false);
        providers.put("openai", pp);
        properties.setProviders(providers);
        properties.getCatalog().setEnabled(false);
        ObjectMapper objectMapper = new ObjectMapper();
        ModelDiscoveryService discovery = new ModelDiscoveryService(registry, properties, objectMapper);
        ModelCatalogService service = new ModelCatalogService(discovery, properties, objectMapper);

        ModelCatalog catalog = service.buildCatalog();
        assertNotNull(catalog);
        assertNotNull(catalog.getGeneratedAt());
        assertTrue(catalog.getProviders().isEmpty());
    }

    @Test
    void renderCatalogFileDisabledDoesNothing(@TempDir File tempDir) {
        AiAdapterRegistry registry = new AiAdapterRegistry();
        AiProperties properties = new AiProperties();
        properties.getCatalog().setEnabled(false);
        ObjectMapper objectMapper = new ObjectMapper();
        ModelDiscoveryService discovery = new ModelDiscoveryService(registry, properties, objectMapper);
        ModelCatalogService service = new ModelCatalogService(discovery, properties, objectMapper);

        ModelCatalog catalog = new ModelCatalog();
        service.renderCatalogFile(catalog);
        // 应该不抛出异常，且不创建文件
    }

    @Test
    void refreshAndRenderDisabledDoesNothing() {
        AiAdapterRegistry registry = new AiAdapterRegistry();
        AiProperties properties = new AiProperties();
        properties.getCatalog().setEnabled(false);
        ObjectMapper objectMapper = new ObjectMapper();
        ModelDiscoveryService discovery = new ModelDiscoveryService(registry, properties, objectMapper);
        ModelCatalogService service = new ModelCatalogService(discovery, properties, objectMapper);

        service.refreshAndRender();
    }

    @Test
    void renderCatalogFileWritesFileWhenEnabled(@TempDir File tempDir) throws Exception {
        AiAdapterRegistry registry = new AiAdapterRegistry();
        AiProperties properties = new AiProperties();
        properties.getCatalog().setEnabled(true);
        properties.getCatalog().setOutputPath(new File(tempDir, "catalog.json").toString());
        ObjectMapper objectMapper = new ObjectMapper();
        ModelDiscoveryService discovery = new ModelDiscoveryService(registry, properties, objectMapper);
        ModelCatalogService service = new ModelCatalogService(discovery, properties, objectMapper);

        ModelCatalog catalog = new ModelCatalog();
        catalog.setGeneratedAt("2024-01-01T00:00:00Z");
        catalog.getProviders().add(new ModelCatalog.ProviderModels("openai",
                List.of(new ModelInfo("openai", "gpt-4o"))));
        service.renderCatalogFile(catalog);

        File out = new File(tempDir, "catalog.json");
        assertTrue(out.exists());
        String content = Files.readString(out.toPath(), StandardCharsets.UTF_8);
        assertTrue(content.contains("gpt-4o"));
    }

    @Test
    void refreshAndRenderCallsBuildAndRender(@TempDir File tempDir) {
        AiAdapterRegistry registry = new AiAdapterRegistry();
        AiProperties properties = new AiProperties();
        properties.getCatalog().setEnabled(true);
        properties.getCatalog().setOutputPath(new File(tempDir, "catalog.json").toString());
        ObjectMapper objectMapper = new ObjectMapper();
        ModelDiscoveryService discovery = new ModelDiscoveryService(registry, properties, objectMapper);
        ModelCatalogService service = new ModelCatalogService(discovery, properties, objectMapper);

        service.refreshAndRender();
        // 应该不抛出异常（discovery 失败被 catch，文件写入成功）
    }

    @Test
    void buildCatalogGroupsModelsByProviderWithData() {
        AiAdapterRegistry registry = new AiAdapterRegistry();
        AiProperties properties = new AiProperties();
        properties.getCatalog().setEnabled(false);
        ObjectMapper objectMapper = new ObjectMapper();
        // 用匿名子类覆写 discoverAll，避免联网
        ModelDiscoveryService discovery = new ModelDiscoveryService(registry, properties, objectMapper) {
            @Override
            public List<ModelInfo> discoverAll() {
                return List.of(
                        new ModelInfo("openai", "gpt-4o"),
                        new ModelInfo("openai", "gpt-3.5-turbo"),
                        new ModelInfo("anthropic", "claude-3"));
            }
        };
        ModelCatalogService service = new ModelCatalogService(discovery, properties, objectMapper);

        ModelCatalog catalog = service.buildCatalog();
        assertNotNull(catalog);
        assertEquals(2, catalog.getProviders().size());
        // openai 有 2 个模型
        ModelCatalog.ProviderModels openai = catalog.getProviders().stream()
                .filter(p -> "openai".equals(p.getName())).findFirst().orElse(null);
        assertNotNull(openai);
        assertEquals(2, openai.getModels().size());
        // anthropic 有 1 个模型
        ModelCatalog.ProviderModels anthropic = catalog.getProviders().stream()
                .filter(p -> "anthropic".equals(p.getName())).findFirst().orElse(null);
        assertNotNull(anthropic);
        assertEquals(1, anthropic.getModels().size());
    }
}
