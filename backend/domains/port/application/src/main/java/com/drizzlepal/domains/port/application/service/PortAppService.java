package com.drizzlepal.domains.port.application.service;

import java.util.List;
import java.util.Map;

import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.port.domain.model.aggregate.Port;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * Port 应用服务接口：CRUD + 调用端口。
 */
public interface PortAppService extends ApplicationService {

    Port createPort(Port port);

    Port getPortById(String id);

    PageResult<Port> pagePorts(Pageable pageable, String keyword, String type, String category, Boolean enabled);

    List<Port> getAllPorts();

    List<Port> getPortsByCategory(String category);

    Port updatePort(Port port);

    void deletePort(String id);

    Map<String, Object> invokePort(String id, Map<String, Object> input);

    boolean existsByCode(String code);
}