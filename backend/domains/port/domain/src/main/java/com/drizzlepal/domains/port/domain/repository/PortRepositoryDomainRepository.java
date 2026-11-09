package com.drizzlepal.domains.port.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.port.domain.model.aggregate.PortDomainAggregate;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;
import com.drizzlepal.domains.port.domain.model.valueobject.PortIdDomainValueObj;

/** 端口仓储。 */
public interface PortRepositoryDomainRepository extends DomainRepository {

    /** 保存端口。 */
    PortDomainAggregate save(PortDomainAggregate port);

    /** 按 ID 查找端口。 */
    Optional<PortDomainAggregate> findById(PortIdDomainValueObj id);

    /** 分页查询端口。 */
    PageResult<PortDomainAggregate> page(Pageable pageable, String keyword, PortTypeDomainEnum type,
            PortCategoryDomainEnum category, Boolean enabled);

    /** 判断名称是否已存在（排除指定 ID）。 */
    boolean existsByNameAndIdNot(String name, PortIdDomainValueObj id);

    /** 按 ID 删除端口。 */
    void deleteById(PortIdDomainValueObj id);

    /** 判断端口代码是否存在。 */
    boolean existsByCode(String code);

    /** 按类别查找端口列表。 */
    List<PortDomainAggregate> findByCategory(PortCategoryDomainEnum category);

    /** 查找所有端口。 */
    List<PortDomainAggregate> findAll();

    /** 按代码查找端口。 */
    Optional<PortDomainAggregate> findByCode(String code);

}