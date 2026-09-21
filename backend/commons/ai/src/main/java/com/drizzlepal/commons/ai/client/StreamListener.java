package com.drizzlepal.commons.ai.client;

/**
 * 流式聊天回调监听器。
 */
public interface StreamListener {

    /**
     * 收到一个新的 chunk。
     *
     * @param delta
     *        本次增量内容
     * @param chunk
     *        完整 chunk（含 id、model、finishReason 等）
     */
    void onChunk(String delta, com.drizzlepal.commons.ai.model.ChatChunk chunk);

    /**
     * 流式完成。
     */
    void onComplete();

    /**
     * 流式出错。
     *
     * @param error
     *        异常
     */
    void onError(Throwable error);
}
