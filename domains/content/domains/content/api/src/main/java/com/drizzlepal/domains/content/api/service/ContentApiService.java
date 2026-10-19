package com.drizzlepal.domains.content.api.service;

import com.drizzlepal.domains.content.api.command.ApiGetContentByIdCommand;
import com.drizzlepal.domains.content.api.result.ApiContentResult;
import com.drizzlepal.domains.common.api.service.ApiService;

/** 内容对外 Dubbo 门面接口。 */
public interface ContentApiService extends ApiService {

    ApiContentResult getContentById(ApiGetContentByIdCommand command);

}
