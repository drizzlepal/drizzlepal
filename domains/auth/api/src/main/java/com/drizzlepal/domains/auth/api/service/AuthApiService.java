package com.drizzlepal.domains.auth.api.service;

import com.drizzlepal.domains.auth.api.command.ApiGetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.api.result.ApiAuthenticationInfoResult;

public interface AuthApiService {

    ApiAuthenticationInfoResult getAuthenticationInfo(ApiGetAuthenticationInfoCommand command);

}
