package com.drizzlepal.domains.content.api.result;

import java.util.List;
import com.drizzlepal.domains.common.api.result.RpcApiResult;

/** 内容结果（对外 RPC 传输用）。 */
public class ContentRpcApiResult implements RpcApiResult {

    private static final long serialVersionUID = 1L;

    private final String id;
    private final String ownerId;
    private final String type;
    private final String title;
    private final String summary;
    private final String bodyFormat;
    private final String body;
    private final String status;
    private final String visibility;
    private final List<ContentTagRpcApiResult> tags;

    /**
     * 构造内容结果。
     *
     * @param id
     *        内容标识
     * @param ownerId
     *        归属用户标识
     * @param type
     *        内容类型
     * @param title
     *        标题
     * @param summary
     *        摘要
     * @param bodyFormat
     *        正文格式
     * @param body
     *        正文内容
     * @param status
     *        状态
     * @param visibility
     *        可见性
     * @param tags
     *        标签列表
     */
    public ContentRpcApiResult(String id, String ownerId, String type, String title, String summary, String bodyFormat,
            String body, String status, String visibility, List<ContentTagRpcApiResult> tags) {
        this.id = id;
        this.ownerId = ownerId;
        this.type = type;
        this.title = title;
        this.summary = summary;
        this.bodyFormat = bodyFormat;
        this.body = body;
        this.status = status;
        this.visibility = visibility;
        this.tags = tags;
    }

    public String getId() {
        return id;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getSummary() {
        return summary;
    }

    public String getBodyFormat() {
        return bodyFormat;
    }

    public String getBody() {
        return body;
    }

    public String getStatus() {
        return status;
    }

    public String getVisibility() {
        return visibility;
    }

    public List<ContentTagRpcApiResult> getTags() {
        return tags;
    }

}
