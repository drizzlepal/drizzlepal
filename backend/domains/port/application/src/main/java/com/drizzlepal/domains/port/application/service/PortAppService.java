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

    PortDomainAggregate createPort(PortDomainAggregate port);

    PortDomainAggregate getPortById(String id);

    PageResult<PortDomainAggregate> pagePorts(Pageable pageable, String keyword, String type, String category,
            Boolean enabled);

    List<PortDomainAggregate> getAllPorts();

    List<PortDomainAggregate> getPortsByCategory(String category);

    PortDomainAggregate updatePort(PortDomainAggregate port);

    void deletePort(String id);

    Map<String, Object> invokePort(String id, Map<String, Object> input);

    boolean existsByCode(String code);
}