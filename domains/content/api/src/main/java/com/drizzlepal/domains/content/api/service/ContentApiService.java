package com.drizzlepal.domains.content.api.service;

import com.drizzlepal.domains.content.api.command.ApiGetContentByIdCommand;
import com.drizzlepal.domains.content.api.result.ApiContentResult;

/** 内容对外 Dubbo 门面接口。 */
public interface ContentApiService {

    ApiContentResult getContentById(ApiGetContentByIdCommand command);

}
