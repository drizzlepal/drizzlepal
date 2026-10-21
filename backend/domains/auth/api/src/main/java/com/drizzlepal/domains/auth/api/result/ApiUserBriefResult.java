package com.drizzlepal.domains.auth.api.result;

import com.drizzlepal.domains.common.api.result.AbstractApiResult;

/** 用户简要信息（供跨域展示场景使用）。 */
public class ApiUserBriefResult extends AbstractApiResult {

    private static final long serialVersionUID = 1L;

    private final String id;

    private final String username;

    /**
     * 构造用户简要信息。
     *
     * @param id
     *        用户 ID
     * @param username
     *        用户名
     */
    public ApiUserBriefResult(String id, String username) {
        this.id = id;
        this.username = username;
    }

    /**
     * 获取用户 ID。
     *
     * @return 用户 ID
     */
    public String getId() {
        return id;
    }

    /**
     * 获取用户名。
     *
     * @return 用户名
     */
    public String getUsername() {
        return username;
    }

}
