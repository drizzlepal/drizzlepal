package com.drizzlepal.domains.agentic.domain.model;

import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderId;
import com.drizzlepal.domains.agentic.domain.model.Provider;
import com.drizzlepal.domains.common.domain.model.auditable.Auditable;
import com.drizzlepal.domains.common.domain.model.auditable.AuditRecord;
import com.drizzlepal.domains.agentic.domain.model.auditable.AuditRecord;
import com.drizzlepal.domains.agentic.domain.model.auditable.AuditRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.InsertResult;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

/**
 * 提供商仓储，负责 CRUD 操作。
 *
 * 遵循 Hexagonal Architecture：业务层通过仓储获取数据，仓储通过 MyBatis-Plus 实现 persistence.
 */
@Mapper
public interface ProviderRepository {

    @Insert
    @InsertResult(id = @Param("id"), name = "insert")
    int insert(Provider provider);

    @Select(id = "id")
    @Param("id")
    Provider findById(UUID id);

    @Select("SELECT * FROM providers WHERE enabled = ?")
    @Param("enabled")
    List<Provider> findAllByEnabled(Boolean enabled);

    @Update
    @Param("id")
    void update(Provider provider);

    @Param("id")
    void delete(UUID id);
}
