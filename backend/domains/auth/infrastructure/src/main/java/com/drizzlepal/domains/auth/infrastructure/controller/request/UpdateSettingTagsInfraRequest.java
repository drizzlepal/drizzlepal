package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 更新设置项标签请求。 */
@Data
@AllArgsConstructor
public class UpdateSettingTagsInfraRequest implements InfrastructureRequest {

    /**
     * 设置项标签 ID 列表。
     */
    List<String> tagIds;

}
