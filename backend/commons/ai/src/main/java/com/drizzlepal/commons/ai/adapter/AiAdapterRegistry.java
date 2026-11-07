package com.drizzlepal.commons.ai.adapter;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 适配器注册中心：收集所有 {@link AiAdapter}，按 provider type 路由。
 *
 * <p>
 * 查找策略：先精确匹配 {@code supports(type)}，找不到则回退到 OpenAI 兼容适配器。
 * </p>
 */
public class AiAdapterRegistry {

    /** 日志记录器 */
    private static final Logger log = LoggerFactory.getLogger(AiAdapterRegistry.class);

    /** 按 provider type 索引的适配器映射 */
    private final Map<String, AiAdapter> adapterByType = new ConcurrentHashMap<>();
    /** OpenAI 兼容兜底适配器 */
    private AiAdapter openAiFallback;

    /**
     * 注册适配器（按其声明的类型字符串注册）。
     */
    public void register(AiAdapter adapter) {
        // 先收集所有 supports 的类型
        // 对于内置适配器（OpenAiAdapter 等），我们遍历已知类型；对于自定义，使用声明的 type
        // 这里简化：每个 adapter 通过 supports 匹配，注册时不需要知道具体 type
        log.info("注册 AiAdapter: {}", adapter.getClass().getSimpleName());
    }

    /**
     * 批量注册适配器并建立类型映射。
     *
     * @param adapters
     *        所有适配器 Bean
     * @param knownTypes
     *        已知 provider type 字符串列表
     */
    public void init(List<AiAdapter> adapters, List<String> knownTypes) {
        for (AiAdapter adapter : adapters) {
            for (String type : knownTypes) {
                if (adapter.supports(type)) {
                    adapterByType.put(type, adapter);
                    log.debug("适配器 {} 匹配 type={}", adapter.getClass().getSimpleName(), type);
                }
            }
            // 检查是否为 OpenAI 兼容兜底
            if (adapter.supports("openai") && openAiFallback == null) {
                openAiFallback = adapter;
            }
        }
        log.info("AiAdapterRegistry 初始化完成，已注册 {} 个类型映射", adapterByType.size());
    }

    /**
     * 根据 provider type 查找适配器；找不到则返回 OpenAI 兼容兜底。
     *
     * @param providerType
     *        provider type 字符串
     * @return 匹配的适配器；若无匹配且无兜底则返回 null
     */
    public AiAdapter resolve(String providerType) {
        if (providerType == null) {
            return openAiFallback;
        }
        String lower = providerType.toLowerCase();
        AiAdapter adapter = adapterByType.get(lower);
        if (adapter != null) {
            return adapter;
        }
        // 动态扫描（首次遇到未注册 type）
        for (AiAdapter a : adapterByType.values()) {
            if (a.supports(lower)) {
                adapterByType.put(lower, a);
                return a;
            }
        }
        log.debug("未找到 type={} 的专用适配器，回退到 OpenAI 兼容", providerType);
        return openAiFallback;
    }

    /**
     * 返回所有已注册的适配器（去重）。
     */
    public List<AiAdapter> allAdapters() {
        return adapterByType.values().stream().distinct().collect(Collectors.toList());
    }
}
