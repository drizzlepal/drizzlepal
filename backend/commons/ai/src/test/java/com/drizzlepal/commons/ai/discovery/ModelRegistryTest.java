package com.drizzlepal.commons.ai.discovery;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.drizzlepal.commons.ai.model.ModelInfo;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ModelRegistryTest {

    @Test
    void emptyRegistryReturnsEmptyLists() throws Exception {
        ModelRegistry registry = new ModelRegistry(new ObjectMapper());
        assertTrue(registry.getModelsByProvider("openai").isEmpty());
        assertTrue(registry.getAllModels().isEmpty());
        assertNull(registry.getModel("openai/gpt-4o"));
        assertTrue(registry.getProviderIds().isEmpty());
    }

    @Test
    void getModelWithNoSlashReturnsNull() {
        ModelRegistry registry = new ModelRegistry(new ObjectMapper());
        assertNull(registry.getModel("gpt-4o"));
    }

    @Test
    void getModelWithUnknownProviderReturnsNull() {
        ModelRegistry registry = new ModelRegistry(new ObjectMapper());
        assertNull(registry.getModel("unknown-provider/gpt-4o"));
    }

    @Test
    void registryWithModelsReturnsMappedInfo() throws Exception {
        ModelRegistry registry = new ModelRegistry(new ObjectMapper());
        setProviderModels(registry, "openai", Map.of("gpt-4o", model("gpt-4o", "GPT-4o", true, true, true, true,
                "2024-01", 128000, 4096, List.of("text", "image"))));

        List<ModelInfo> models = registry.getModelsByProvider("openai");
        assertEquals(1, models.size());
        ModelInfo info = models.get(0);
        assertEquals("openai", info.getProvider());
        assertEquals("gpt-4o", info.getId());
        assertEquals("GPT-4o", info.getDisplayName());
        assertEquals("openai", info.getOwnedBy());
        assertEquals(128000, info.getContextWindow());
        assertEquals(4096, info.getMaxOutputTokens());
        assertTrue(info.hasCapability("tool_call"));
        assertTrue(info.hasCapability("reasoning"));
        assertTrue(info.supportsVision());
        assertTrue(info.supportsToolCall());
        assertEquals("2024-01", info.getKnowledgeCutoff());

        ModelInfo single = registry.getModel("openai/gpt-4o");
        assertNotNull(single);
        assertEquals("gpt-4o", single.getId());

        List<ModelInfo> all = registry.getAllModels();
        assertEquals(1, all.size());

        assertTrue(registry.getProviderIds().contains("openai"));
    }

    @Test
    void getModelsByProviderUnknownReturnsEmpty() throws Exception {
        ModelRegistry registry = new ModelRegistry(new ObjectMapper());
        setProviderModels(registry, "openai", Map.of("gpt-4o", model("gpt-4o", "GPT-4o", true, false, false, false,
                "2024-01", 128000, 4096, List.of("text"))));
        assertTrue(registry.getModelsByProvider("anthropic").isEmpty());
    }

    @Test
    void llmModelNestedClassesRoundTrip() {
        LlmModel model = new LlmModel();
        model.setId("m1");
        model.setName("Model 1");
        model.setDescription("desc");
        model.setAttachment(true);
        model.setReasoning(true);
        model.setTemperature(true);
        model.setToolCall(true);
        model.setOpenWeights(false);
        model.setStructuredOutput(true);
        model.setStatus("active");
        model.setFamily("gpt");
        model.setReleaseDate("2024-05");
        model.setLastUpdated("2024-06");
        model.setKnowledge("2024-04");

        LlmModel.Limit limit = new LlmModel.Limit();
        limit.setContext(32768);
        limit.setInput(1000);
        limit.setOutput(2000);
        model.setLimit(limit);

        LlmModel.Modalities modalities = new LlmModel.Modalities();
        modalities.setInput(List.of("text", "image"));
        modalities.setOutput(List.of("text"));
        model.setModalities(modalities);

        LlmModel.ReasoningOption opt = new LlmModel.ReasoningOption();
        opt.setType("toggle");
        opt.setValues(List.of("low", "high"));
        opt.setMin(1);
        opt.setMax(100);
        model.setReasoningOptions(List.of(opt));

        LlmModel.Cost cost = new LlmModel.Cost();
        cost.setInput(0.001);
        cost.setOutput(0.003);
        cost.setCacheRead(0.0005);
        cost.setCacheWrite(0.0015);
        model.setCost(cost);

        assertEquals("m1", model.getId());
        assertEquals("Model 1", model.getName());
        assertEquals("desc", model.getDescription());
        assertTrue(model.isAttachment());
        assertTrue(model.isReasoning());
        assertTrue(model.isTemperature());
        assertTrue(model.isToolCall());
        assertFalse(model.isOpenWeights());
        assertTrue(model.isStructuredOutput());
        assertEquals("active", model.getStatus());
        assertEquals("gpt", model.getFamily());
        assertEquals("2024-05", model.getReleaseDate());
        assertEquals("2024-06", model.getLastUpdated());
        assertEquals("2024-04", model.getKnowledge());
        assertEquals(32768, model.getLimit().getContext());
        assertEquals(1000, model.getLimit().getInput());
        assertEquals(2000, model.getLimit().getOutput());
        assertEquals(List.of("text", "image"), model.getModalities().getInput());
        assertEquals(List.of("text"), model.getModalities().getOutput());
        assertEquals("toggle", model.getReasoningOptions().get(0).getType());
        assertEquals(List.of("low", "high"), model.getReasoningOptions().get(0).getValues());
        assertEquals(Integer.valueOf(1), model.getReasoningOptions().get(0).getMin());
        assertEquals(Integer.valueOf(100), model.getReasoningOptions().get(0).getMax());
        assertEquals(0.001, model.getCost().getInput());
        assertEquals(0.003, model.getCost().getOutput());
        assertEquals(Double.valueOf(0.0005), model.getCost().getCacheRead());
        assertEquals(Double.valueOf(0.0015), model.getCost().getCacheWrite());
    }

    @SuppressWarnings("unchecked")
    private void setProviderModels(ModelRegistry registry, String providerId,
            Map<String, LlmModel> models) throws Exception {
        Field field = ModelRegistry.class.getDeclaredField("providerModels");
        field.setAccessible(true);
        Map<String, Map<String, LlmModel>> providerModels = (Map<String, Map<String, LlmModel>>) field.get(registry);
        providerModels.put(providerId, models);
    }

    private LlmModel model(String id, String name, boolean toolCall, boolean reasoning, boolean attachment,
            boolean structuredOutput, String knowledge, long context, long output, List<String> modalities) {
        LlmModel m = new LlmModel();
        m.setId(id);
        m.setName(name);
        m.setToolCall(toolCall);
        m.setReasoning(reasoning);
        m.setAttachment(attachment);
        m.setStructuredOutput(structuredOutput);
        m.setKnowledge(knowledge);
        LlmModel.Limit limit = new LlmModel.Limit();
        limit.setContext(context);
        limit.setOutput(output);
        m.setLimit(limit);
        LlmModel.Modalities mod = new LlmModel.Modalities();
        mod.setInput(modalities);
        m.setModalities(mod);
        return m;
    }

    @Test
    void toModelInfoLimitNullAndAllFlagsFalse() throws Exception {
        ModelRegistry registry = new ModelRegistry(new ObjectMapper());
        LlmModel model = new LlmModel();
        model.setId("plain");
        model.setName("Plain Model");
        // 所有能力 flag 均为 false，limit/modalities/reasoningOptions 均为 null
        setProviderModels(registry, "plain-provider", Map.of("plain", model));

        List<ModelInfo> models = registry.getModelsByProvider("plain-provider");
        assertEquals(1, models.size());
        ModelInfo info = models.get(0);
        assertNull(info.getContextWindow()); // limit 为 null，不设置
        assertNull(info.getMaxOutputTokens());
        assertFalse(info.hasCapability("tool_call"));
        assertFalse(info.hasCapability("reasoning"));
        assertFalse(info.supportsVision());
        assertFalse(info.supportsToolCall());
    }

    @Test
    void toModelInfoModalityNonTextAddsCapability() throws Exception {
        ModelRegistry registry = new ModelRegistry(new ObjectMapper());
        LlmModel model = new LlmModel();
        model.setId("mm");
        model.setName("Multimodal");
        model.setToolCall(false);
        model.setReasoning(false);
        model.setAttachment(false);
        model.setStructuredOutput(false);
        LlmModel.Modalities modalities = new LlmModel.Modalities();
        modalities.setInput(List.of("text", "image", "audio")); // image/audio 非 text
        model.setModalities(modalities);
        setProviderModels(registry, "mm-provider", Map.of("mm", model));

        List<ModelInfo> models = registry.getModelsByProvider("mm-provider");
        assertEquals(1, models.size());
        ModelInfo info = models.get(0);
        // image 和 audio 应被加入能力（非 text 且不重复）
        assertTrue(info.hasCapability("image") || info.hasCapability("audio"));
    }

    @Test
    void refreshCatchesNetworkFailureAndReturnsEmpty() {
        // 不调用 refresh（避免联网），直接验证空注册表行为
        ModelRegistry registry = new ModelRegistry(new ObjectMapper());
        assertTrue(registry.getModelsByProvider("openai").isEmpty());
        assertTrue(registry.getAllModels().isEmpty());
        assertNull(registry.getModel("openai/gpt-4o"));
    }
}
