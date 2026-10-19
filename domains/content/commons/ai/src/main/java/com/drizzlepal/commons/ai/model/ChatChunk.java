package com.drizzlepal.commons.ai.model;

/**
 * 流式聊天 chunk（provider 无关）。
 */
public class ChatChunk {

    /** 响应 ID */
    private String id;

    /** 模型 */
    private String model;

    /** 本次 delta 内容 */
    private String delta;

    /** 推理/思考链 delta 内容 */
    private String reasoningDelta;

    /** 结束原因（最后一条 chunk 有值） */
    private String finishReason;

    /** token 用量（最后一条 chunk 有值） */
    private ChatResponse.Usage usage;

    /** 是否为结束 chunk */
    private boolean done;

    public ChatChunk() {}

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getDelta() {
        return delta;
    }

    public void setDelta(String delta) {
        this.delta = delta;
    }

    public String getReasoningDelta() {
        return reasoningDelta;
    }

    public void setReasoningDelta(String reasoningDelta) {
        this.reasoningDelta = reasoningDelta;
    }

    public String getFinishReason() {
        return finishReason;
    }

    public void setFinishReason(String finishReason) {
        this.finishReason = finishReason;
    }

    public ChatResponse.Usage getUsage() {
        return usage;
    }

    public void setUsage(ChatResponse.Usage usage) {
        this.usage = usage;
    }

    public boolean isDone() {
        return done;
    }

    public void setDone(boolean done) {
        this.done = done;
    }
}
