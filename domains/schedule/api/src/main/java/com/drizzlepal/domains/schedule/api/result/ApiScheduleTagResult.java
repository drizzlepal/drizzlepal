package com.drizzlepal.domains.schedule.api.result;

import com.drizzlepal.domains.common.api.result.AbstractApiResult;

/** 日程标签结果（数据来自标签领域）。 */
public class ApiScheduleTagResult extends AbstractApiResult {

    private static final long serialVersionUID = 1L;

    private final String id;

    private final String name;

    private final String categoryId;

    private final String color;

    public ApiScheduleTagResult(String id, String name, String categoryId, String color) {
        this.id = id;
        this.name = name;
        this.categoryId = categoryId;
        this.color = color;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public String getColor() {
        return color;
    }

}
