package com.drizzlepal.domains.risk.api;

import com.drizzlepal.domains.common.api.RpcApi;
import com.drizzlepal.domains.risk.api.command.RiskJudgeRpcApiCommand;
import com.drizzlepal.domains.risk.api.result.RiskJudgeRpcApiResult;

/**
 * 风控跨域门面：提供统一的风险判定入口，供业务域在关键操作点（登录/注册/转账/提现等） 调用，由风控域基础设施实现
 * {@code RiskApiServiceImpl} 执行判定并返回结果。
 */
public interface RiskRpcApi extends RpcApi {

    /**
     * 执行一次风险判定。
     *
     * @param command
     *        风险判定入参（scene/userId/identifier/ip/deviceId/traceId/extraParams）
     * @return 判定结果（决策/等级/分数/命中规则/原因）
     */
    RiskJudgeRpcApiResult judge(RiskJudgeRpcApiCommand command);
}
