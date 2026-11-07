package com.drizzlepal.commons.ai.discovery;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * models.dev API 响应的模型元数据。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class LlmModel {

    /** 模型 ID */
    private String id;
    /** 模型显示名称 */
    private String name;
    /** 模型描述 */
    private String description;
    /** 是否支持附件（多模态输入） */
    private boolean attachment;
    /** 是否支持推理模式 */
    private boolean reasoning;

    /** 是否支持工具调用 */
    @JsonProperty("tool_call")
    private boolean toolCall;

    /** 是否支持 temperature 参数 */
    private boolean temperature;

    /** 发布日期 */
    @JsonProperty("release_date")
    private String releaseDate;

    /** 最后更新日期 */
    @JsonProperty("last_updated")
    private String lastUpdated;

    /** 输入/输出模态 */
    private Modalities modalities;

    /** 是否开放权重 */
    @JsonProperty("open_weights")
    private boolean openWeights;

    /** 额度限制 */
    private Limit limit;
    /** 模型系列 */
    private String family;
    /** 知识截止日期 */
    private String knowledge;

    /** 是否支持结构化输出 */
    @JsonProperty("structured_output")
    private boolean structuredOutput;

    /** 推理选项列表 */
    @JsonProperty("reasoning_options")
    private List<ReasoningOption> reasoningOptions;

    /** Token 成本信息 */
    private Cost cost;
    /** 模型状态 */
    private String status;

    // --- 嵌套类型 ---

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Modalities {
        /** 输入模态列表 */
        private List<String> input;
        /** 输出模态列表 */
        private List<String> output;

        public List<String> getInput() {
            return input;
        }

        public void setInput(List<String> input) {
            this.input = input;
        }

        public List<String> getOutput() {
            return output;
        }

        public void setOutput(List<String> output) {
            this.output = output;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Limit {
        /** 上下文窗口大小 */
        private long context;
        /** 输入 Token 额度 */
        private long input;
        /** 输出 Token 额度 */
        private long output;

        public long getContext() {
            return context;
        }

        public void setContext(long context) {
            this.context = context;
        }

        public long getInput() {
            return input;
        }

        public void setInput(long input) {
            this.input = input;
        }

        public long getOutput() {
            return output;
        }

        public void setOutput(long output) {
            this.output = output;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ReasoningOption {
        /** 推理类型 */
        private String type;
        /** 推理类型可选值 */
        private List<String> values;
        /** 最小推理 budget */
        private Integer min;
        /** 最大推理 budget */
        private Integer max;

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public List<String> getValues() {
            return values;
        }

        public void setValues(List<String> values) {
            this.values = values;
        }

        public Integer getMin() {
            return min;
        }

        public void setMin(Integer min) {
            this.min = min;
        }

        public Integer getMax() {
            return max;
        }

        public void setMax(Integer max) {
            this.max = max;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Cost {
        /** 输入 Token 单价 */
        private double input;
        /** 输出 Token 单价 */
        private double output;

        /** 缓存读 Token 单价 */
        @JsonProperty("cache_read")
        private Double cacheRead;

        /** 缓存写 Token 单价 */
        @JsonProperty("cache_write")
        private Double cacheWrite;

        public double getInput() {
            return input;
        }

        public void setInput(double input) {
            this.input = input;
        }

        public double getOutput() {
            return output;
        }

        public void setOutput(double output) {
            this.output = output;
        }

        public Double getCacheRead() {
            return cacheRead;
        }

        public void setCacheRead(Double cacheRead) {
            this.cacheRead = cacheRead;
        }

        public Double getCacheWrite() {
            return cacheWrite;
        }

        public void setCacheWrite(Double cacheWrite) {
            this.cacheWrite = cacheWrite;
        }
    }

    // --- getters/setters ---

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isAttachment() {
        return attachment;
    }

    public void setAttachment(boolean attachment) {
        this.attachment = attachment;
    }

    public boolean isReasoning() {
        return reasoning;
    }

    public void setReasoning(boolean reasoning) {
        this.reasoning = reasoning;
    }

    public boolean isToolCall() {
        return toolCall;
    }

    public void setToolCall(boolean toolCall) {
        this.toolCall = toolCall;
    }

    public boolean isTemperature() {
        return temperature;
    }

    public void setTemperature(boolean temperature) {
        this.temperature = temperature;
    }

    public String getReleaseDate() {
        return releaseDate;
    }

    public void setReleaseDate(String releaseDate) {
        this.releaseDate = releaseDate;
    }

    public String getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(String lastUpdated) {
        this.lastUpdated = lastUpdated;
    }

    public Modalities getModalities() {
        return modalities;
    }

    public void setModalities(Modalities modalities) {
        this.modalities = modalities;
    }

    public boolean isOpenWeights() {
        return openWeights;
    }

    public void setOpenWeights(boolean openWeights) {
        this.openWeights = openWeights;
    }

    public Limit getLimit() {
        return limit;
    }

    public void setLimit(Limit limit) {
        this.limit = limit;
    }

    public String getFamily() {
        return family;
    }

    public void setFamily(String family) {
        this.family = family;
    }

    public String getKnowledge() {
        return knowledge;
    }

    public void setKnowledge(String knowledge) {
        this.knowledge = knowledge;
    }

    public boolean isStructuredOutput() {
        return structuredOutput;
    }

    public void setStructuredOutput(boolean structuredOutput) {
        this.structuredOutput = structuredOutput;
    }

    public List<ReasoningOption> getReasoningOptions() {
        return reasoningOptions;
    }

    public void setReasoningOptions(List<ReasoningOption> reasoningOptions) {
        this.reasoningOptions = reasoningOptions;
    }

    public Cost getCost() {
        return cost;
    }

    public void setCost(Cost cost) {
        this.cost = cost;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
