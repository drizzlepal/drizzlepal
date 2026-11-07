package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "登录请求")
public class LoginInfraRequest implements InfrastructureRequest {

    /** 登录标识（用户名或用户编码）。 */
    @NotBlank(message = "登录标识不能为空")
    @Schema(description = "登录标识（用户名或用户编码）")
    private String identifier;

    /** 密码。 */
    @NotBlank(message = "密码不能为空")
    @Schema(description = "密码")
    private String password;

    /** 设备类型。 */
    @Schema(description = "设备类型")
    private String deviceType;

    /** 设备标识。 */
    @Schema(description = "设备标识")
    private String deviceId;

    public String getIdentifier() {
        return identifier;
    }

    public void setIdentifier(String identifier) {
        this.identifier = identifier;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getDeviceType() {
        return deviceType;
    }

    public void setDeviceType(String deviceType) {
        this.deviceType = deviceType;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

}
