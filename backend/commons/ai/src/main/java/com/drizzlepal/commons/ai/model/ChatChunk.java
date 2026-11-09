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

    /** 构造空流式聊天 chunk。 */
    public ChatChunk() {}

    /** 获取响应 ID。 */
    public String getId() {
        return id;
    }

    /** 设置响应 ID。 */
    public void setId(String id) {
        this.id = id;
    }

    /** 获取模型名称。 */
    public String getModel() {
        return model;
    }

    /** 设置模型名称。 */
    public void setModel(String model) {
        this.model = model;
    }

    /** 获取本次 delta 内容。 */
    public String getDelta() {
        return delta;
    }

    /** 设置本次 delta 内容。 */
    public void setDelta(String delta) {
        this.delta = delta;
    }

    /** 获取推理/思考链 delta 内容。 */
    public String getReasoningDelta() {
        return reasoningDelta;
    }

    /** 设置推理/思考链 delta 内容。 */
    public void setReasoningDelta(String reasoningDelta) {
        this.reasoningDelta = reasoningDelta;
    }

    /** 获取结束原因。 */
    public String getFinishReason() {
        return finishReason;
    }

    /** 设置结束原因。 */
    public void setFinishReason(String finishReason) {
        this.finishReason = finishReason;
    }

    /** 获取 token 用量。 */
    public ChatResponse.Usage getUsage() {
        return usage;
    }

    /** 设置 token 用量。 */
    public void setUsage(ChatResponse.Usage usage) {
        this.usage = usage;
    }

    /** 是否为结束 chunk。 */
    public boolean isDone() {
        return done;
    }

    /** 设置是否为结束 chunk。 */
    public void setDone(boolean done) {
        this.done = done;
    }
}
