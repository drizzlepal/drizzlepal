package com.drizzlepal.domains.port.application.service;

import java.util.List;
import java.util.Map;

import com.drizzlepal.domains.common.application.port.TransactionPort;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.port.application.port.PortTypeRegistryAppPort;
import com.drizzlepal.domains.port.domain.model.aggregate.Port;
import com.drizzlepal.domains.port.domain.model.enums.PortCategory;
import com.drizzlepal.domains.port.domain.model.enums.PortType;
import com.drizzlepal.domains.port.domain.repository.PortRepository;
import com.drizzlepal.domains.port.domain.model.valueobject.PortId;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * Port 应用服务实现。
 */
public class PortAppServiceImpl implements PortAppService, ApplicationService {

    private final PortRepository portRepository;

    private final PortTypeRegistryAppPort portTypeRegistry;

    private final TransactionPort transactionPort;

    public PortAppServiceImpl(PortRepository portRepository, PortTypeRegistryAppPort portTypeRegistry,
            TransactionPort transactionPort) {
        this.portRepository = portRepository;
        this.portTypeRegistry = portTypeRegistry;
        this.transactionPort = transactionPort;
    }

    @Override
    public Port createPort(Port port) {
        return transactionPort.execute(() -> {
            return portRepository.save(port);
        });
    }

    @Override
    public Port getPortById(String id) {
        return portRepository.findById(PortId.of(id)).orElse(null);
    }

    @Override
    public PageResult<Port> pagePorts(Pageable pageable, String keyword, String type, String category,
            Boolean enabled) {
        PortType portType = (type != null && !type.isBlank()) ? PortType.valueOf(type.toUpperCase()) : null;
        PortCategory portCategory = (category != null && !category.isBlank())
                ? PortCategory.valueOf(category.toUpperCase())
                : null;
        return portRepository.page(pageable, keyword, portType, portCategory, enabled);
    }

    @Override
    public List<Port> getAllPorts() {
        return portRepository.findAll();
    }

    @Override
    public List<Port> getPortsByCategory(String category) {
        return portRepository.findByCategory(PortCategory.valueOf(category.toUpperCase()));
    }

    @Override
    public Port updatePort(Port port) {
        return transactionPort.execute(() -> {
            return portRepository.save(port);
        });
    }

    @Override
    public void deletePort(String id) {
        transactionPort.execute(() -> {
            portRepository.deleteById(PortId.of(id));
        });
    }

    @Override
    public Map<String, Object> invokePort(String id, Map<String, Object> input) {
        Port port = getPortById(id);
        if (port == null) {
            throw new IllegalArgumentException("Port not found: " + id);
        }
        if (!port.getEnabled()) {
            throw new IllegalStateException("Port is disabled: " + id);
        }

        com.drizzlepal.domains.port.domain.port.Port portBean = portTypeRegistry.findByCode(port.getCode()).orElseThrow(
                () -> new IllegalStateException("Port implementation not found for code: " + port.getCode()));

        return portBean.execute(input, port.getConfig());
    }

    @Override
    public boolean existsByCode(String code) {
        return portRepository.existsByCode(code);
    }
}