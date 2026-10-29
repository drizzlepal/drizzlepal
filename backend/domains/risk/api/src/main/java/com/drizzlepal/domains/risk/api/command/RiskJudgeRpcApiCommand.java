package com.drizzlepal.domains.risk.api.command;

import com.drizzlepal.domains.common.api.command.RpcApiCommand;

/**
 * 风险判定应用入参：由业务域调用方构造，经 {@code RiskRpcApi.judge} 投递到风控引擎。
 *
 * <p>
 * 所有字段均可空，为空即不过滤；scene 为必填，用于匹配对应场景的风控规则。
 * </p>
 */
public record RiskJudgeRpcApiCommand(String scene, String userId, String identifier,
        String ip, String deviceId, String traceId, String extraParams) implements RpcApiCommand {

    private static final long serialVersionUID = 1L;
}
