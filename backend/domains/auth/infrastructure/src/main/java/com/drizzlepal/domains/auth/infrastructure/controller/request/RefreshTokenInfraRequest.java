package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "刷新令牌请求")
public class RefreshTokenInfraRequest implements InfrastructureRequest {

    /** 刷新令牌。 */
    @NotBlank(message = "刷新令牌不能为空")
    @Schema(description = "刷新令牌")
    private String refreshToken;

    /** 获取刷新令牌。 */
    public String getRefreshToken() {
        return refreshToken;
    }

    /** 设置刷新令牌。 */
    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }

}
