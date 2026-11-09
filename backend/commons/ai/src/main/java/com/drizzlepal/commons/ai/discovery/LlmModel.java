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

        /**
         * 获取输入模态列表。
         *
         * @return 输入模态列表
         */
        public List<String> getInput() {
            return input;
        }

        /**
         * 设置输入模态列表。
         *
         * @param input 输入模态列表
         */
        public void setInput(List<String> input) {
            this.input = input;
        }

        /**
         * 获取输出模态列表。
         *
         * @return 输出模态列表
         */
        public List<String> getOutput() {
            return output;
        }

        /**
         * 设置输出模态列表。
         *
         * @param output 输出模态列表
         */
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

        /**
         * 获取上下文窗口大小。
         *
         * @return 上下文窗口大小
         */
        public long getContext() {
            return context;
        }

        /**
         * 设置上下文窗口大小。
         *
         * @param context 上下文窗口大小
         */
        public void setContext(long context) {
            this.context = context;
        }

        /**
         * 获取输入 Token 额度。
         *
         * @return 输入 Token 额度
         */
        public long getInput() {
            return input;
        }

        /**
         * 设置输入 Token 额度。
         *
         * @param input 输入 Token 额度
         */
        public void setInput(long input) {
            this.input = input;
        }

        /**
         * 获取输出 Token 额度。
         *
         * @return 输出 Token 额度
         */
        public long getOutput() {
            return output;
        }

        /**
         * 设置输出 Token 额度。
         *
         * @param output 输出 Token 额度
         */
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

        /**
         * 获取推理类型。
         *
         * @return 推理类型
         */
        public String getType() {
            return type;
        }

        /**
         * 设置推理类型。
         *
         * @param type 推理类型
         */
        public void setType(String type) {
            this.type = type;
        }

        /**
         * 获取推理类型可选值。
         *
         * @return 推理类型可选值
         */
        public List<String> getValues() {
            return values;
        }

        /**
         * 设置推理类型可选值。
         *
         * @param values 推理类型可选值
         */
        public void setValues(List<String> values) {
            this.values = values;
        }

        /**
         * 获取最小推理 budget。
         *
         * @return 最小推理 budget
         */
        public Integer getMin() {
            return min;
        }

        /**
         * 设置最小推理 budget。
         *
         * @param min 最小推理 budget
         */
        public void setMin(Integer min) {
            this.min = min;
        }

        /**
         * 获取最大推理 budget。
         *
         * @return 最大推理 budget
         */
        public Integer getMax() {
            return max;
        }

        /**
         * 设置最大推理 budget。
         *
         * @param max 最大推理 budget
         */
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

        /**
         * 获取输入 Token 单价。
         *
         * @return 输入 Token 单价
         */
        public double getInput() {
            return input;
        }

        /**
         * 设置输入 Token 单价。
         *
         * @param input 输入 Token 单价
         */
        public void setInput(double input) {
            this.input = input;
        }

        /**
         * 获取输出 Token 单价。
         *
         * @return 输出 Token 单价
         */
        public double getOutput() {
            return output;
        }

        /**
         * 设置输出 Token 单价。
         *
         * @param output 输出 Token 单价
         */
        public void setOutput(double output) {
            this.output = output;
        }

        /**
         * 获取缓存读 Token 单价。
         *
         * @return 缓存读 Token 单价
         */
        public Double getCacheRead() {
            return cacheRead;
        }

        /**
         * 设置缓存读 Token 单价。
         *
         * @param cacheRead 缓存读 Token 单价
         */
        public void setCacheRead(Double cacheRead) {
            this.cacheRead = cacheRead;
        }

        /**
         * 获取缓存写 Token 单价。
         *
         * @return 缓存写 Token 单价
         */
        public Double getCacheWrite() {
            return cacheWrite;
        }

        /**
         * 设置缓存写 Token 单价。
         *
         * @param cacheWrite 缓存写 Token 单价
         */
        public void setCacheWrite(Double cacheWrite) {
            this.cacheWrite = cacheWrite;
        }
    }

    // --- getters/setters ---

    /**
     * 获取模型 ID。
     *
     * @return 模型 ID
     */
    public String getId() {
        return id;
    }

    /**
     * 设置模型 ID。
     *
     * @param id 模型 ID
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * 获取模型显示名称。
     *
     * @return 模型显示名称
     */
    public String getName() {
        return name;
    }

    /**
     * 设置模型显示名称。
     *
     * @param name 模型显示名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取模型描述。
     *
     * @return 模型描述
     */
    public String getDescription() {
        return description;
    }

    /**
     * 设置模型描述。
     *
     * @param description 模型描述
     */
    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * 是否支持附件（多模态输入）。
     *
     * @return 是否支持附件
     */
    public boolean isAttachment() {
        return attachment;
    }

    /**
     * 设置是否支持附件。
     *
     * @param attachment 是否支持附件
     */
    public void setAttachment(boolean attachment) {
        this.attachment = attachment;
    }

    /**
     * 是否支持推理模式。
     *
     * @return 是否支持推理模式
     */
    public boolean isReasoning() {
        return reasoning;
    }

    /**
     * 设置是否支持推理模式。
     *
     * @param reasoning 是否支持推理模式
     */
    public void setReasoning(boolean reasoning) {
        this.reasoning = reasoning;
    }

    /**
     * 是否支持工具调用。
     *
     * @return 是否支持工具调用
     */
    public boolean isToolCall() {
        return toolCall;
    }

    /**
     * 设置是否支持工具调用。
     *
     * @param toolCall 是否支持工具调用
     */
    public void setToolCall(boolean toolCall) {
        this.toolCall = toolCall;
    }

    /**
     * 是否支持 temperature 参数。
     *
     * @return 是否支持 temperature 参数
     */
    public boolean isTemperature() {
        return temperature;
    }

    /**
     * 设置是否支持 temperature 参数。
     *
     * @param temperature 是否支持 temperature 参数
     */
    public void setTemperature(boolean temperature) {
        this.temperature = temperature;
    }

    /**
     * 获取发布日期。
     *
     * @return 发布日期
     */
    public String getReleaseDate() {
        return releaseDate;
    }

    /**
     * 设置发布日期。
     *
     * @param releaseDate 发布日期
     */
    public void setReleaseDate(String releaseDate) {
        this.releaseDate = releaseDate;
    }

    /**
     * 获取最后更新日期。
     *
     * @return 最后更新日期
     */
    public String getLastUpdated() {
        return lastUpdated;
    }

    /**
     * 设置最后更新日期。
     *
     * @param lastUpdated 最后更新日期
     */
    public void setLastUpdated(String lastUpdated) {
        this.lastUpdated = lastUpdated;
    }

    /**
     * 获取输入/输出模态。
     *
     * @return 输入/输出模态
     */
    public Modalities getModalities() {
        return modalities;
    }

    /**
     * 设置输入/输出模态。
     *
     * @param modalities 输入/输出模态
     */
    public void setModalities(Modalities modalities) {
        this.modalities = modalities;
    }

    /**
     * 是否开放权重。
     *
     * @return 是否开放权重
     */
    public boolean isOpenWeights() {
        return openWeights;
    }

    /**
     * 设置是否开放权重。
     *
     * @param openWeights 是否开放权重
     */
    public void setOpenWeights(boolean openWeights) {
        this.openWeights = openWeights;
    }

    /**
     * 获取额度限制。
     *
     * @return 额度限制
     */
    public Limit getLimit() {
        return limit;
    }

    /**
     * 设置额度限制。
     *
     * @param limit 额度限制
     */
    public void setLimit(Limit limit) {
        this.limit = limit;
    }

    /**
     * 获取模型系列。
     *
     * @return 模型系列
     */
    public String getFamily() {
        return family;
    }

    /**
     * 设置模型系列。
     *
     * @param family 模型系列
     */
    public void setFamily(String family) {
        this.family = family;
    }

    /**
     * 获取知识截止日期。
     *
     * @return 知识截止日期
     */
    public String getKnowledge() {
        return knowledge;
    }

    /**
     * 设置知识截止日期。
     *
     * @param knowledge 知识截止日期
     */
    public void setKnowledge(String knowledge) {
        this.knowledge = knowledge;
    }

    /**
     * 是否支持结构化输出。
     *
     * @return 是否支持结构化输出
     */
    public boolean isStructuredOutput() {
        return structuredOutput;
    }

    /**
     * 设置是否支持结构化输出。
     *
     * @param structuredOutput 是否支持结构化输出
     */
    public void setStructuredOutput(boolean structuredOutput) {
        this.structuredOutput = structuredOutput;
    }

    /**
     * 获取推理选项列表。
     *
     * @return 推理选项列表
     */
    public List<ReasoningOption> getReasoningOptions() {
        return reasoningOptions;
    }

    /**
     * 设置推理选项列表。
     *
     * @param reasoningOptions 推理选项列表
     */
    public void setReasoningOptions(List<ReasoningOption> reasoningOptions) {
        this.reasoningOptions = reasoningOptions;
    }

    /**
     * 获取 Token 成本信息。
     *
     * @return Token 成本信息
     */
    public Cost getCost() {
        return cost;
    }

    /**
     * 设置 Token 成本信息。
     *
     * @param cost Token 成本信息
     */
    public void setCost(Cost cost) {
        this.cost = cost;
    }

    /**
     * 获取模型状态。
     *
     * @return 模型状态
     */
    public String getStatus() {
        return status;
    }

    /**
     * 设置模型状态。
     *
     * @param status 模型状态
     */
    public void setStatus(String status) {
        this.status = status;
    }
}
