package com.drizzlepal.domains.port.application.service;

import java.util.List;
import java.util.Map;

import com.drizzlepal.domains.common.application.port.TransactionPort;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.port.application.port.PortTypeRegistryAppPort;
import com.drizzlepal.domains.port.domain.model.aggregate.PortDomainAggregate;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;
import com.drizzlepal.domains.port.domain.repository.PortRepositoryDomainRepository;
import com.drizzlepal.domains.port.domain.model.valueobject.PortIdDomainValueObj;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * PortDomainAggregate 应用服务实现。
 */
public class PortAppServiceImpl implements PortAppService, ApplicationService {

    /**
     * 端口仓储
     */
    private final PortRepositoryDomainRepository portRepository;

    /**
     * 端口类型注册应用端口
     */
    private final PortTypeRegistryAppPort portTypeRegistry;

    /**
     * 事务端口
     */
    private final TransactionPort transactionPort;

    /**
     * 构造端口应用服务实现。
     *
     * @param portRepository     端口仓储
     * @param portTypeRegistry   端口类型注册应用端口
     * @param transactionPort    事务端口
     */
    public PortAppServiceImpl(PortRepositoryDomainRepository portRepository, PortTypeRegistryAppPort portTypeRegistry,
            TransactionPort transactionPort) {
        this.portRepository = portRepository;
        this.portTypeRegistry = portTypeRegistry;
        this.transactionPort = transactionPort;
    }

    @Override
    public PortDomainAggregate createPort(PortDomainAggregate port) {
        return transactionPort.execute(() -> {
            return portRepository.save(port);
        });
    }

    @Override
    public PortDomainAggregate getPortById(String id) {
        return portRepository.findById(PortIdDomainValueObj.of(id)).orElseGet(() -> null);
    }

    @Override
    public PageResult<PortDomainAggregate> pagePorts(Pageable pageable, String keyword, String type, String category,
            Boolean enabled) {
        PortTypeDomainEnum portType = (type != null && !type.isBlank()) ? PortTypeDomainEnum.valueOf(type.toUpperCase())
                : null;
        PortCategoryDomainEnum portCategory = (category != null && !category.isBlank())
                ? PortCategoryDomainEnum.valueOf(category.toUpperCase())
                : null;
        return portRepository.page(pageable, keyword, portType, portCategory, enabled);
    }

    @Override
    public List<PortDomainAggregate> getAllPorts() {
        return portRepository.findAll();
    }

    @Override
    public List<PortDomainAggregate> getPortsByCategory(String category) {
        return portRepository.findByCategory(PortCategoryDomainEnum.valueOf(category.toUpperCase()));
    }

    @Override
    public PortDomainAggregate updatePort(PortDomainAggregate port) {
        return transactionPort.execute(() -> {
            return portRepository.save(port);
        });
    }

    @Override
    public void deletePort(String id) {
        transactionPort.execute(() -> {
            portRepository.deleteById(PortIdDomainValueObj.of(id));
        });
    }

    @Override
    public Map<String, Object> invokePort(String id, Map<String, Object> input) {
        PortDomainAggregate port = getPortById(id);
        if (port == null) {
            throw new IllegalArgumentException("PortDomainAggregate not found: " + id);
        }
        if (!port.getEnabled()) {
            throw new IllegalStateException("PortDomainAggregate is disabled: " + id);
        }

        com.drizzlepal.domains.port.domain.port.PortDomainPort portBean = portTypeRegistry.findByCode(port.getCode())
                .orElseThrow(() -> new IllegalStateException(
                        "PortDomainAggregate implementation not found for code: " + port.getCode()));

        return portBean.execute(input, port.getConfig());
    }

    @Override
    public boolean existsByCode(String code) {
        return portRepository.existsByCode(code);
    }
}