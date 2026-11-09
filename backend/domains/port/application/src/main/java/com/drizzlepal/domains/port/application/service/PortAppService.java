package com.drizzlepal.domains.port.application.service;

import java.util.List;
import java.util.Map;

import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.port.domain.model.aggregate.PortDomainAggregate;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * PortDomainAggregate 应用服务接口：CRUD + 调用端口。
 */
public interface PortAppService extends ApplicationService {

    /** 创建端口。 */
    PortDomainAggregate createPort(PortDomainAggregate port);

    /** 按 ID 查找端口。 */
    PortDomainAggregate getPortById(String id);

    /** 分页查询端口。 */
    PageResult<PortDomainAggregate> pagePorts(Pageable pageable, String keyword, String type, String category,
            Boolean enabled);

    /** 查找所有端口。 */
    List<PortDomainAggregate> getAllPorts();

    /** 按类别查找端口列表。 */
    List<PortDomainAggregate> getPortsByCategory(String category);

    /** 更新端口。 */
    PortDomainAggregate updatePort(PortDomainAggregate port);

    /** 按 ID 删除端口。 */
    void deletePort(String id);

    /** 调用端口。 */
    Map<String, Object> invokePort(String id, Map<String, Object> input);

    /** 判断编码是否已存在。 */
    boolean existsByCode(String code);
}