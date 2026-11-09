package com.drizzlepal.domains.risk.api.command;

import com.drizzlepal.domains.common.api.command.RpcApiCommand;

/**
 * 风险判定应用入参：由业务域调用方构造，经 {@code RiskRpcApi.judge} 投递到风控引擎。
 *
 * <p>
 * 所有字段均可空，为空即不过滤；scene 为必填，用于匹配对应场景的风控规则。
 * </p>
 */
public class RiskJudgeRpcApiCommand implements RpcApiCommand {

    private static final long serialVersionUID = 1L;

    /**
     * 风控场景码，用于匹配对应场景的风控规则
     */
    private final String scene;

    /**
     * 用户唯一标识
     */
    private final String userId;

    /**
     * 用户身份标识符
     */
    private final String identifier;

    /**
     * 客户端 IP 地址
     */
    private final String ip;

    /**
     * 设备唯一标识
     */
    private final String deviceId;

    /**
     * 调用链追踪 ID
     */
    private final String traceId;

    /**
     * 扩展参数，JSON 格式
     */
    private final String extraParams;

    /**
     * 构造风险判定应用入参。
     *
     * @param scene        风控场景码，用于匹配对应场景的风控规则
     * @param userId       用户唯一标识
     * @param identifier   用户身份标识符
     * @param ip           客户端 IP 地址
     * @param deviceId     设备唯一标识
     * @param traceId      调用链追踪 ID
     * @param extraParams  扩展参数，JSON 格式
     */
    public RiskJudgeRpcApiCommand(String scene, String userId, String identifier, String ip, String deviceId,
            String traceId, String extraParams) {
        this.scene = scene;
        this.userId = userId;
        this.identifier = identifier;
        this.ip = ip;
        this.deviceId = deviceId;
        this.traceId = traceId;
        this.extraParams = extraParams;
    }

    /** 获取风险评估场景。 */
    public String getScene() {
        return scene;
    }

    /** 获取用户 ID。 */
    public String getUserId() {
        return userId;
    }

    /** 获取标识符。 */
    public String getIdentifier() {
        return identifier;
    }

    /** 获取客户端 IP。 */
    public String getIp() {
        return ip;
    }

    /** 获取设备 ID。 */
    public String getDeviceId() {
        return deviceId;
    }

    /** 获取链路追踪 ID。 */
    public String getTraceId() {
        return traceId;
    }

    /** 获取额外参数。 */
    public String getExtraParams() {
        return extraParams;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        RiskJudgeRpcApiCommand that = (RiskJudgeRpcApiCommand) o;
        return scene.equals(that.scene) && userId.equals(that.userId) && identifier.equals(that.identifier)
                && ip.equals(that.ip) && deviceId.equals(that.deviceId) && traceId.equals(that.traceId)
                && extraParams.equals(that.extraParams);
    }

    @Override
    public int hashCode() {
        int result = scene.hashCode();
        result = 31 * result + userId.hashCode();
        result = 31 * result + identifier.hashCode();
        result = 31 * result + ip.hashCode();
        result = 31 * result + deviceId.hashCode();
        result = 31 * result + traceId.hashCode();
        result = 31 * result + extraParams.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "RiskJudgeRpcApiCommand{scene='" + scene + "', userId='" + userId + "', identifier='" + identifier
                + "', ip='" + ip + "', deviceId='" + deviceId + "', traceId='" + traceId + "', extraParams='"
                + extraParams + "'}";
    }

}
