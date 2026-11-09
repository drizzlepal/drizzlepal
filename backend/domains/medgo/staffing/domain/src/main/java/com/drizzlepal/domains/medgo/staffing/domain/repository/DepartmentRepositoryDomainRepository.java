package com.drizzlepal.domains.medgo.staffing.domain.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DepartmentDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DepartmentIdDomainValueObj;

public interface DepartmentRepositoryDomainRepository extends DomainRepository {

    /** 保存科室。 */
    DepartmentDomainAggregate save(DepartmentDomainAggregate department);

    /** 按 ID 查找科室。 */
    Optional<DepartmentDomainAggregate> findById(DepartmentIdDomainValueObj id);

    /** 按 ID 删除科室。 */
    void deleteById(DepartmentIdDomainValueObj id);

    /** 判断名称是否已存在（排除指定 ID）。 */
    boolean existsByNameAndIdNot(String name, String id);

    /** 按 ID 集合查找科室列表。 */
    List<DepartmentDomainAggregate> listByIds(Set<String> deptIds);

}