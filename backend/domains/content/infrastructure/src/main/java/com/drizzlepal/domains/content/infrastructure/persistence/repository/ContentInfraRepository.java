package com.drizzlepal.domains.content.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.content.domain.model.aggregate.ContentDomainAggregate;
import com.drizzlepal.domains.content.domain.model.enums.ContentSortDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.ContentStatusDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.VisibilityDomainEnum;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentIdDomainValueObj;
import com.drizzlepal.domains.content.domain.repository.ContentRepositoryDomainRepository;
import com.drizzlepal.domains.content.infrastructure.assembler.ContentInfraAssembler;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentInfraDataObj;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentTagRelationInfraDataObj;
import com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentInfraMapper;
import com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentTagInfraMapper;

@Repository
public class ContentInfraRepository extends BaseMybatisPlusRepository<ContentInfraMapper, ContentInfraDataObj>
        implements ContentRepositoryDomainRepository {

    /** 内容装配器。 */
    private final ContentInfraAssembler contentAssembler;

    /** 内容标签关联 Mapper。 */
    private final ContentTagInfraMapper contentTagMapper;

    /** 令牌上下文提供者。 */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造 ContentInfraRepository。
     *
     * @param contentMapper        内容 Mapper
     * @param contentAssembler     内容装配器
     * @param contentTagMapper     内容标签关联 Mapper
     * @param tokenContextProvider 令牌上下文提供者
     */
    public ContentInfraRepository(ContentInfraMapper contentMapper, ContentInfraAssembler contentAssembler,
            ContentTagInfraMapper contentTagMapper, TokenContextProvider tokenContextProvider) {
        super(contentMapper);
        this.contentAssembler = contentAssembler;
        this.contentTagMapper = contentTagMapper;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    @Transactional
    public ContentDomainAggregate save(ContentDomainAggregate content) {
        ContentInfraDataObj contentDO = contentAssembler.toDataObject(content);
        saveOrUpdate(contentDO);
        replaceTags(content.getId().getValue(), content.getTagIds());
        content.setCreatedAt(contentDO.getCreatedAt());
        content.setUpdatedAt(contentDO.getUpdatedAt());
        content.setCreatedBy(contentDO.getCreatedBy());
        content.setUpdatedBy(contentDO.getUpdatedBy());
        return content;
    }

    @Override
    @Transactional
    public ContentDomainAggregate saveWithCreateDedupe(ContentDomainAggregate content, LocalDateTime duplicateSince) {
        if (content.getContentHash() != null) {
            mapper.acquireCreateDedupeLock(content.getOwnerId() + ":" + content.getContentHash());
            QueryWrapper<ContentInfraDataObj> wrapper = new QueryWrapper<>();
            wrapper.eq("owner_id", content.getOwnerId());
            wrapper.eq("content_hash", content.getContentHash());
            wrapper.eq("deleted", Boolean.FALSE);
            wrapper.ge("created_at", duplicateSince);
            wrapper.orderByDesc("created_at");
            wrapper.last("limit 1");
            ContentInfraDataObj duplicate = mapper.selectOne(wrapper);
            if (duplicate != null) {
                return contentAssembler.toDomain(duplicate,
                        contentTagMapper.selectTagIdsByContentId(duplicate.getId()));
            }
        }
        return save(content);
    }

    @Override
    public void increaseHeatScore(ContentIdDomainValueObj id) {
        mapper.incrementHeatScore(id.getValue());
    }

    @Override
    public void increaseUserRead(ContentIdDomainValueObj id, String userId) {
        if (userId == null || userId.isBlank()) {
            return;
        }
        mapper.upsertUserRead(userId, id.getValue());
    }

    @Override
    public Optional<ContentDomainAggregate> findById(ContentIdDomainValueObj id) {
        return findActiveById(id.getValue()).map(dataObject -> contentAssembler.toDomain(dataObject,
                contentTagMapper.selectTagIdsByContentId(dataObject.getId())));
    }

    @Override
    public Optional<ContentDomainAggregate> findByOwnerIdAndIdempotencyKey(String ownerId, String idempotencyKey) {
        if (ownerId == null || idempotencyKey == null || idempotencyKey.isBlank()) {
            return Optional.empty();
        }
        QueryWrapper<ContentInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("owner_id", ownerId);
        wrapper.eq("idempotency_key", idempotencyKey);
        wrapper.eq("deleted", Boolean.FALSE);
        ContentInfraDataObj dataObject = mapper.selectOne(wrapper);
        if (dataObject == null) {
            return Optional.empty();
        }
        return Optional.of(contentAssembler.toDomain(dataObject,
                contentTagMapper.selectTagIdsByContentId(dataObject.getId())));
    }

    @Override
    public void deleteById(ContentIdDomainValueObj id) {
        findById(id).ifPresent(content -> {
            content.markDeleted(tokenContextProvider.getUserId().orElseGet(() -> null));
            ContentInfraDataObj dataObject = new ContentInfraDataObj();
            dataObject.setId(content.getId().getValue());
            dataObject.setDeletedBy(content.getDeletedBy());
            dataObject.setDeletedAt(content.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    /** 内容所属：按属主与关键字查询活跃记录。 */
    public List<ContentDomainAggregate> findByOwnerAndKeyword(String ownerId, String keyword) {
        QueryWrapper<ContentInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("owner_id", ownerId);
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like("title", keyword).or().like("summary", keyword));
        }
        wrapper.orderByDesc("updated_at");
        return mapper.selectList(wrapper).stream().map(dataObject -> contentAssembler.toDomain(dataObject,
                contentTagMapper.selectTagIdsByContentId(dataObject.getId()))).toList();
    }

    /**
     * 一次性把一批内容的标签查回来，按 contentId 分组。
     *
     * <p>逐行调用 {@code selectTagIdsByContentId} 是 N+1：列表页 100 行就是 100 次数据库往返，
     * 实测这一项把一次公开分页从 ~150ms 拖到 ~850ms。</p>
     *
     * @param contentIds 内容 ID 列表
     * @return contentId → 标签 ID 列表
     */
    private Map<String, List<String>> loadTagIdsByContentIds(List<String> contentIds) {
        if (contentIds.isEmpty()) {
            return Map.of();
        }
        Map<String, List<String>> grouped = new HashMap<>();
        for (ContentTagRelationInfraDataObj relation : contentTagMapper.selectByContentIds(contentIds)) {
            grouped.computeIfAbsent(relation.getContentId(), key -> new ArrayList<>()).add(relation.getTagId());
        }
        return grouped;
    }

    private void replaceTags(String contentId, List<String> tagIds) {
        // 并发安全：避免「全量 delete + 逐条 insert」在并发 save 交叠时撞 content_tag 复合主键。
        // 仅删除不在新集合中的关联；新集合为空则等价全删。插入用批量 ON CONFLICT DO NOTHING upsert（幂等）。
        if (tagIds == null || tagIds.isEmpty()) {
            contentTagMapper.deleteByContentIdAndTagIdsNotIn(contentId, List.of());
            return;
        }
        contentTagMapper.deleteByContentIdAndTagIdsNotIn(contentId, tagIds);
        LocalDateTime now = LocalDateTime.now();
        List<ContentTagRelationInfraDataObj> relations = tagIds.stream()
                .filter(tagId -> tagId != null && !tagId.isBlank()).distinct().map(tagId -> {
                    ContentTagRelationInfraDataObj relation = new ContentTagRelationInfraDataObj();
                    relation.setContentId(contentId);
                    relation.setTagId(tagId);
                    relation.setCreatedAt(now);
                    return relation;
                }).toList();
        if (!relations.isEmpty()) {
            contentTagMapper.insertBatch(relations);
        }
    }

    @Override
    protected void beforeCreate(ContentInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(ContentInfraDataObj existed, ContentInfraDataObj current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElseGet(() -> null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

    @Override
    public List<ContentDomainAggregate> findByIds(List<ContentIdDomainValueObj> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        List<String> idValues = ids.stream().map(ContentIdDomainValueObj::getValue).toList();
        QueryWrapper<ContentInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.in("id", idValues);
        wrapper.eq("deleted", Boolean.FALSE);
        return mapper.selectList(wrapper).stream().map(dataObject -> contentAssembler.toDomain(dataObject,
                contentTagMapper.selectTagIdsByContentId(dataObject.getId()))).toList();
    }

    @Override
    public PageResult<ContentDomainAggregate> findPage(int page, int size, String keyword, String type,
            List<String> tagIds, String ownerId) {
        Page<ContentInfraDataObj> mpPage = new Page<>(page, size);
        QueryWrapper<ContentInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (ownerId != null && !ownerId.isBlank()) {
            wrapper.eq("owner_id", ownerId);
        }
        if (type != null && !type.isBlank()) {
            wrapper.eq("type", type);
        }
        if (keyword != null && !keyword.isBlank()) {
            // PG ILIKE：大小写不敏感；属主控制台检索只匹配标题/摘要
            String kw = "%" + keyword + "%";
            wrapper.and(w -> w.apply("title ILIKE {0}", kw).or().apply("summary ILIKE {0}", kw));
        }
        if (tagIds != null && !tagIds.isEmpty()) {
            List<String> contentIds = contentTagMapper.selectContentIdsByTagIds(tagIds);
            if (contentIds.isEmpty()) {
                return new PageResult<>(List.of(), 0, page, size);
            }
            wrapper.in("id", contentIds);
        }
        wrapper.orderByDesc("updated_at");
        mpPage = mapper.selectPage(mpPage, wrapper);
        List<ContentInfraDataObj> rows = mpPage.getRecords();
        Map<String, List<String>> tagIdsByContent = loadTagIdsByContentIds(
                rows.stream().map(ContentInfraDataObj::getId).toList());
        List<ContentDomainAggregate> records = rows.stream()
                .map(dataObject -> contentAssembler.toDomain(dataObject,
                        tagIdsByContent.getOrDefault(dataObject.getId(), List.of())))
                .toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

    @Override
    public List<ContentDomainAggregate> findByTitleLike(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        QueryWrapper<ContentInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        String kw = "%" + keyword + "%";
        wrapper.apply("title ILIKE {0}", kw);
        wrapper.orderByDesc("updated_at");
        return mapper.selectList(wrapper).stream().map(dataObject -> contentAssembler.toDomain(dataObject,
                contentTagMapper.selectTagIdsByContentId(dataObject.getId()))).toList();
    }

    @Override
    public PageResult<ContentDomainAggregate> findPublicPage(int page, int size, String keyword, String type,
            List<String> tagIds, ContentSortDomainEnum sort, String readerId) {
        // 费曼学习法排序需要登录用户维度；未登录（readerId 空）或非 FEYNMAN 走通用分支
        boolean personalized = sort == ContentSortDomainEnum.FEYNMAN && readerId != null && !readerId.isBlank();
        List<ContentInfraDataObj> rows;
        long total;
        if (personalized) {
            List<String> contentIds = null;
            if (tagIds != null && !tagIds.isEmpty()) {
                contentIds = contentTagMapper.selectContentIdsByTagIds(tagIds);
                if (contentIds.isEmpty()) {
                    return new PageResult<>(List.of(), 0, page, size);
                }
            }
            // 「用户阅览次数 + 内容标签数」之和降序，同分按更新时间倒序
            IPage<ContentInfraDataObj> feynman = mapper.selectPublicPageFeynman(new Page<>(page, size),
                    readerId, keyword, contentIds);
            rows = feynman.getRecords();
            total = feynman.getTotal();
        } else {
            Page<ContentInfraDataObj> mpPage = new Page<>(page, size);
            QueryWrapper<ContentInfraDataObj> wrapper = new QueryWrapper<>();
            wrapper.eq("deleted", Boolean.FALSE);
            // 匿名公开只读语义：仅已发布且公开可见
            wrapper.eq("status", ContentStatusDomainEnum.PUBLISHED.name());
            wrapper.eq("visibility", VisibilityDomainEnum.PUBLIC.name());
            if (type != null && !type.isBlank()) {
                wrapper.eq("type", type);
            }
            if (keyword != null && !keyword.isBlank()) {
                // PG ILIKE：大小写不敏感；全文检索覆盖标题/摘要/正文
                String kw = "%" + keyword + "%";
                wrapper.and(w -> w.apply("title ILIKE {0}", kw).or().apply("summary ILIKE {0}", kw).or()
                        .apply("body ILIKE {0}", kw));
            }
            if (tagIds != null && !tagIds.isEmpty()) {
                List<String> contentIds = contentTagMapper.selectContentIdsByTagIds(tagIds);
                if (contentIds.isEmpty()) {
                    return new PageResult<>(List.of(), 0, page, size);
                }
                wrapper.in("id", contentIds);
            }
            if (sort == ContentSortDomainEnum.LATEST) {
                wrapper.orderByDesc("updated_at");
            } else {
                // 公开口径缺省按热度优先，同热度则按更新时间倒序
                wrapper.orderByDesc("heat_score", "updated_at");
            }
            Page<ContentInfraDataObj> result = mapper.selectPage(mpPage, wrapper);
            rows = result.getRecords();
            total = result.getTotal();
        }
        Map<String, List<String>> tagIdsByContent = loadTagIdsByContentIds(
                rows.stream().map(ContentInfraDataObj::getId).toList());
        List<ContentDomainAggregate> records = rows.stream()
                .map(dataObject -> contentAssembler.toDomain(dataObject,
                        tagIdsByContent.getOrDefault(dataObject.getId(), List.of())))
                .toList();
        return new PageResult<>(records, total, page, size);
    }

}
