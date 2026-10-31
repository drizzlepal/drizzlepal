package com.drizzlepal.domains.tool.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.tool.domain.model.aggregate.ToolDomainAggregate;
import com.drizzlepal.domains.tool.domain.model.valueobject.ToolIdDomainValueObj;

/** 工具仓储。 */
public interface ToolRepositoryDomainRepository extends DomainRepository {

    /**
     * 保存工具（含标签关联重建）。
     *
     * @param tool
     *        工具聚合
     * @return 保存后的工具聚合
     */
    ToolDomainAggregate save(ToolDomainAggregate tool);

    /**
     * 按标识查询工具。
     *
     * @param id
     *        工具标识
     * @return 工具聚合
     */
    Optional<ToolDomainAggregate> findById(ToolIdDomainValueObj id);

    /**
     * 按编码查询工具。
     *
     * @param code
     *        工具编码
     * @return 工具聚合
     */
    Optional<ToolDomainAggregate> findByCode(String code);

    /**
     * 软删除工具。
     *
     * @param id
     *        工具标识
     */
    void deleteById(ToolIdDomainValueObj id);

    /**
     * 校验编码是否已存在（排除指定标识）。
     *
     * @param code
     *        工具编码
     * @param excludeId
     *        排除的工具标识（创建时为 null）
     * @return 是否已存在
     */
    boolean existsByCode(String code, String excludeId);

    /**
     * 按标签标识统计被引用的工具标识列表。
     *
     * @param tagIds
     *        标签标识列表
     * @return 工具标识列表
     */
    List<String> findToolIdsByTagIds(List<String> tagIds);

    /**
     * 按标签标识统计引用数（软删除工具不计）。
     *
     * @param tagId
     *        标签标识
     * @return 引用数
     */
    long countByTagId(String tagId);

    /**
     * 标签合并时重映射标签标识。
     *
     * @param fromTagId
     *        原标签标识
     * @param toTagId
     *        目标标签标识
     */
    void remapTagId(String fromTagId, String toTagId);

    /**
     * 分页查询工具。
     *
     * @param page
     *        页码
     * @param size
     *        每页数量
     * @param keyword
     *        关键字（匹配名称/编码/描述）
     * @param category
     *        类别（可空）
     * @param enabledOnly
     *        是否仅返回启用工具
     * @param tagIds
     *        标签过滤（可空）
     * @return 工具分页
     */
    PageResult<ToolDomainAggregate> findPage(int page, int size, String keyword, String category, boolean enabledOnly,
            List<String> tagIds);

}
