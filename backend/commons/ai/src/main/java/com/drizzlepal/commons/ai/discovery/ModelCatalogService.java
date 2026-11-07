package com.drizzlepal.commons.ai.discovery;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.drizzlepal.commons.ai.config.AiProperties;
import com.drizzlepal.commons.ai.model.ModelCatalog;
import com.drizzlepal.commons.ai.model.ModelInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 模型目录服务：聚合模型发现结果，生成统一目录（运行时查询 + 静态文件输出）。
 */
public class ModelCatalogService {

    /** 日志记录器 */
    private static final Logger log = LoggerFactory.getLogger(ModelCatalogService.class);

    /** 模型发现服务 */
    private final ModelDiscoveryService discoveryService;
    /** AI 模块配置属性 */
    private final AiProperties properties;
    /** JSON 序列化器 */
    private final ObjectMapper objectMapper;

    /**
     * 构造模型目录服务。
     *
     * @param discoveryService
     *        模型发现服务
     * @param properties
     *        AI 模块配置
     * @param objectMapper
     *        JSON 序列化器
     */
    public ModelCatalogService(ModelDiscoveryService discoveryService, AiProperties properties,
            ObjectMapper objectMapper) {
        this.discoveryService = discoveryService;
        this.properties = properties;
        this.objectMapper = objectMapper.copy().enable(SerializationFeature.INDENT_OUTPUT);
    }

    /**
     * 构建当前时刻的模型目录。
     *
     * @return 目录对象
     */
    public ModelCatalog buildCatalog() {
        List<ModelInfo> allModels = discoveryService.discoverAll();

        // 按 provider 分组
        Map<String, List<ModelInfo>> grouped = new LinkedHashMap<>();
        for (ModelInfo model : allModels) {
            grouped.computeIfAbsent(model.getProvider(), k -> new ArrayList<>()).add(model);
        }

        ModelCatalog catalog = new ModelCatalog();
        catalog.setGeneratedAt(Instant.now().toString());
        for (Map.Entry<String, List<ModelInfo>> entry : grouped.entrySet()) {
            catalog.getProviders().add(new ModelCatalog.ProviderModels(entry.getKey(), entry.getValue()));
        }
        return catalog;
    }

    /**
     * 将模型目录写入静态 JSON 文件。
     *
     * @param catalog
     *        目录对象（null 则自动 build）
     */
    public void renderCatalogFile(ModelCatalog catalog) {
        if (!properties.getCatalog().isEnabled()) {
            return;
        }
        if (catalog == null) {
            catalog = buildCatalog();
        }

        String outputPath = properties.getCatalog().getOutputPath();
        if (outputPath == null || outputPath.isBlank()) {
            return;
        }

        try {
            File file = new File(outputPath);
            File parent = file.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
                objectMapper.writeValue(writer, catalog);
            }
            log.info("模型目录已写入: {}", file.getAbsolutePath());
        } catch (Exception e) {
            log.error("模型目录写入失败 outputPath={}", outputPath, e);
        }
    }

    /**
     * 启动时刷新并写入模型目录文件。
     */
    public void refreshAndRender() {
        if (!properties.getCatalog().isEnabled()) {
            return;
        }
        log.info("开始刷新模型目录...");
        ModelCatalog catalog = buildCatalog();
        int totalModels = catalog.getProviders().stream().mapToInt(p -> p.getModels().size()).sum();
        log.info("模型发现完成，共 {} 个 provider / {} 个模型", catalog.getProviders().size(), totalModels);
        renderCatalogFile(catalog);
    }
}
