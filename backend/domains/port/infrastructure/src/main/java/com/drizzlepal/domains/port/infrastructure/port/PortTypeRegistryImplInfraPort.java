package com.drizzlepal.domains.port.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.port.application.port.PortTypeRegistryAppPort;
import com.drizzlepal.domains.port.application.service.PortAppService;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.port.PortDomainPort;

import jakarta.annotation.PostConstruct;

/**
 * 端口类型注册表：扫描 Spring 容器中所有 {@link PortDomainPort} 实现并按分类注册。
 *
 * <p>
 * 启动时通过 {@link ApplicationContext} 自动发现所有标注 {@code @Component} 的
 * {@link PortDomainPort} Bean， 按 {@link PortCategoryDomainEnum} 分组缓存，供
 * {@link PortAppService} 调用时按分类/代码查找。
 * </p>
 */
@Component
public class PortTypeRegistryImplInfraPort implements PortTypeRegistryAppPort, InfrastructurePort {

    /**
     * 按端口分类缓存的端口实现列表。
     */
    private final Map<PortCategoryDomainEnum, List<PortDomainPort>> portsByCategory = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * 按端口代码缓存的端口实现。
     */
    private final Map<String, PortDomainPort> portsByCode = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Spring 应用上下文，用于启动时扫描 PortDomainPort Bean。
     */
    @Autowired
    private ApplicationContext applicationContext;

    /**
     * 启动后扫描并注册所有 PortDomainPort Bean。
     */
    @PostConstruct
    public void registerPorts() {
        Map<String, PortDomainPort> portBeans = applicationContext.getBeansOfType(PortDomainPort.class);
        for (PortDomainPort port : portBeans.values()) {
            String code = port.getCode();
            PortCategoryDomainEnum category = port.getCategory();

            // 注册到分类映射
            portsByCategory.computeIfAbsent(category, k -> new java.util.ArrayList<>()).add(port);

            // 注册到代码映射（代码唯一）
            if (portsByCode.containsKey(code)) {
                throw new IllegalStateException("端口代码重复: " + code);
            }
            portsByCode.put(code, port);
        }
    }

    /**
     * 按代码查找端口。
     */
    @Override
    public Optional<PortDomainPort> findByCode(String code) {
        return Optional.ofNullable(portsByCode.get(code));
    }

    /**
     * 按代码获取端口（别名方法）。
     */
    public Optional<PortDomainPort> getByCode(String code) {
        return findByCode(code);
    }

    /**
     * 获取指定分类下的所有端口。
     */
    public List<PortDomainPort> getByCategory(PortCategoryDomainEnum category) {
        return portsByCategory.getOrDefault(category, List.of());
    }

    /**
     * 获取所有已注册端口。
     */
    public List<PortDomainPort> getAll() {
        return List.copyOf(portsByCode.values());
    }

    /**
     * 判断端口代码是否已注册。
     */
    public boolean contains(String code) {
        return portsByCode.containsKey(code);
    }
}