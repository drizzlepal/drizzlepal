package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;
import com.drizzlepal.commons.security.crypto.HybridCryptoService;
import com.drizzlepal.commons.security.crypto.EncryptedPayload;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "登录请求")
public class LoginInfraRequest implements InfrastructureRequest {

    /** 登录标识（用户名或用户编码）。 */
    @NotBlank(message = "登录标识不能为空")
    @Schema(description = "登录标识（用户名或用户编码）")
    private String identifier;

    /** 密码（明文，兼容旧版本，逐步废弃）。 */
    @Schema(description = "密码（明文，兼容旧版本，逐步废弃）")
    private String password;

    /** 加密后的密码载荷（推荐使用）。 */
    @Schema(description = "加密后的密码载荷（推荐使用）")
    private EncryptedPayload encryptedPassword;

    /** 设备类型。 */
    @Schema(description = "设备类型")
    private String deviceType;

    /** 设备标识。 */
    @Schema(description = "设备标识")
    private String deviceId;

    /** 获取登录标识（用户名或用户编码）。 */
    public String getIdentifier() {
        return identifier;
    }

    /** 设置登录标识（用户名或用户编码）。 */
    public void setIdentifier(String identifier) {
        this.identifier = identifier;
    }

    /** 获取密码（明文，兼容旧版本）。 */
    public String getPassword() {
        return password;
    }

    /** 设置密码（明文，兼容旧版本）。 */
    public void setPassword(String password) {
        this.password = password;
    }

    /** 获取加密后的密码载荷。 */
    public EncryptedPayload getEncryptedPassword() {
        return encryptedPassword;
    }

    /** 设置加密后的密码载荷。 */
    public void setEncryptedPassword(EncryptedPayload encryptedPassword) {
        this.encryptedPassword = encryptedPassword;
    }

    /** 获取设备类型。 */
    public String getDeviceType() {
        return deviceType;
    }

    /** 设置设备类型。 */
    public void setDeviceType(String deviceType) {
        this.deviceType = deviceType;
    }

    /** 获取设备标识。 */
    public String getDeviceId() {
        return deviceId;
    }

    /** 设置设备标识。 */
    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    /** 获取明文密码（优先解密加密载荷，兼容旧版明文密码）。 */
    public String getPlainPassword(HybridCryptoService cryptoService) {
        if (encryptedPassword != null) {
            return cryptoService.decryptPassword(
                    encryptedPassword.encryptedKey(), encryptedPassword.iv(),
                    encryptedPassword.ciphertext(), encryptedPassword.tag());
        }
        return password;
    }
}