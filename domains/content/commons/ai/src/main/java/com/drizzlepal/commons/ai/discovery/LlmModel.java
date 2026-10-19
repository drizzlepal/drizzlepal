package com.drizzlepal.commons.ai.discovery;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * models.dev API 响应的模型元数据。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class LlmModel {

    private String id;
    private String name;
    private String description;
    private boolean attachment;
    private boolean reasoning;

    @JsonProperty("tool_call")
    private boolean toolCall;

    private boolean temperature;

    @JsonProperty("release_date")
    private String releaseDate;

    @JsonProperty("last_updated")
    private String lastUpdated;

    private Modalities modalities;

    @JsonProperty("open_weights")
    private boolean openWeights;

    private Limit limit;
    private String family;
    private String knowledge;

    @JsonProperty("structured_output")
    private boolean structuredOutput;

    @JsonProperty("reasoning_options")
    private List<ReasoningOption> reasoningOptions;

    private Cost cost;
    private String status;

    // --- 嵌套类型 ---

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Modalities {
        private List<String> input;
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
        private long context;
        private long input;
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
        private String type;
        private List<String> values;
        private Integer min;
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
        private double input;
        private double output;

        @JsonProperty("cache_read")
        private Double cacheRead;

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
