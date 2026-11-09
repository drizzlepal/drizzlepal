package com.drizzlepal.domains.content.api.result;

import java.util.List;
import com.drizzlepal.domains.common.api.result.RpcApiResult;

/** 内容结果（对外 RPC 传输用）。 */
public class ContentRpcApiResult implements RpcApiResult {

    private static final long serialVersionUID = 1L;

    /**
     * 内容标识
     */
    private final String id;
    /**
     * 归属用户标识
     */
    private final String ownerId;
    /**
     * 内容类型
     */
    private final String type;
    /**
     * 标题
     */
    private final String title;
    /**
     * 摘要
     */
    private final String summary;
    /**
     * 正文格式
     */
    private final String bodyFormat;
    /**
     * 正文内容
     */
    private final String body;
    /**
     * 状态
     */
    private final String status;
    /**
     * 可见性
     */
    private final String visibility;
    /**
     * 标签列表
     */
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

    /** 获取内容标识。 */
    public String getId() {
        return id;
    }

    /** 获取归属用户标识。 */
    public String getOwnerId() {
        return ownerId;
    }

    /** 获取内容类型。 */
    public String getType() {
        return type;
    }

    /** 获取标题。 */
    public String getTitle() {
        return title;
    }

    /** 获取摘要。 */
    public String getSummary() {
        return summary;
    }

    /** 获取正文格式。 */
    public String getBodyFormat() {
        return bodyFormat;
    }

    /** 获取正文内容。 */
    public String getBody() {
        return body;
    }

    /** 获取状态。 */
    public String getStatus() {
        return status;
    }

    /** 获取可见性。 */
    public String getVisibility() {
        return visibility;
    }

    /** 获取标签列表。 */
    public List<ContentTagRpcApiResult> getTags() {
        return tags;
    }

}
