package com.drizzlepal.domains.risk.application.service;

import java.util.List;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.application.dto.RuleStatsAppDto;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 风控规则管理服务。
 */
public interface RiskAppService extends ApplicationService {

    /** 创建风控规则。 */
    RiskRuleDomainValueObj create(String code, String name, String scene, int priority, String conditionsJson,
            String action, String message, String operatorId);

    /** 更新风控规则。 */
    RiskRuleDomainValueObj update(String id, String name, String scene, int priority, String conditionsJson,
            String action, String message, String operatorId);

    /** 启用规则。 */
    void enable(String id, String operatorId);

    /** 禁用规则。 */
    void disable(String id, String operatorId);

    /** 删除规则。 */
    void delete(String id);

    /** 分页查询规则。 */
    PageResult<RiskRuleDomainValueObj> page(String code, String name, String scene, String status, int page, int size);

    /** 按 ID 查看规则详情。 */
    RiskRuleDomainValueObj detail(String id);

    /** 查找指定场景下已启用的规则。 */
    List<RiskRuleDomainValueObj> listEnabledByScene(String scene);

    /** 查询规则统计。 */
    RuleStatsAppDto stats();
}
