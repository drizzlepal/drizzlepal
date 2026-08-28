package com.drizzlepal.domains.content.api.result;

import java.util.List;
import com.drizzlepal.domains.common.api.result.AbstractApiResult;

/** 内容结果（对外 RPC 传输用）。 */
public class ApiContentResult extends AbstractApiResult {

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
    private final List<ApiContentTagResult> tags;

    public ApiContentResult(String id, String ownerId, String type, String title, String summary, String bodyFormat,
            String body, String status, String visibility, List<ApiContentTagResult> tags) {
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

    public List<ApiContentTagResult> getTags() {
        return tags;
    }

}
