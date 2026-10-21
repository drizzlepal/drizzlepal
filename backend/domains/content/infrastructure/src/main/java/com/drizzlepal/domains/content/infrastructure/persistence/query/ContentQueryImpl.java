package com.drizzlepal.domains.content.infrastructure.persistence.query;

import java.util.List;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.content.application.query.ContentQuery;
import com.drizzlepal.domains.content.domain.exception.ContentNotFoundException;
import com.drizzlepal.domains.content.domain.model.aggregate.Content;
import com.drizzlepal.domains.content.domain.model.enums.ContentStatus;
import com.drizzlepal.domains.content.domain.model.enums.Visibility;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentId;
import com.drizzlepal.domains.content.infrastructure.persistence.assembler.ContentAssembler;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentDO;
import com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentMapper;
import com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentTagMapper;

@Component
public class ContentQueryImpl implements ContentQuery {

    private final ContentMapper contentMapper;

    private final ContentTagMapper contentTagMapper;

    private final ContentAssembler contentAssembler;

    /**
     * 构造 ContentQueryImpl。
     *
     * @param contentMapper    内容 Mapper
     * @param contentTagMapper 内容标签关联 Mapper
     * @param contentAssembler 内容装配器
     */
    public ContentQueryImpl(ContentMapper contentMapper, ContentTagMapper contentTagMapper,
            ContentAssembler contentAssembler) {
        this.contentMapper = contentMapper;
        this.contentTagMapper = contentTagMapper;
        this.contentAssembler = contentAssembler;
    }

    @Override
    public Content findById(ContentId id) {
        QueryWrapper<ContentDO> wrapper = new QueryWrapper<>();
        wrapper.eq("id", id.getValue());
        wrapper.eq("deleted", Boolean.FALSE);
        ContentDO dataObject = contentMapper.selectOne(wrapper);
        Content content = dataObject == null ? null
                : contentAssembler.toDomain(dataObject, contentTagMapper.selectTagIdsByContentId(dataObject.getId()));
        if (content == null) {
            throw new ContentNotFoundException(id.getValue());
        }
        return content;
    }

    @Override
    public List<Content> findByIds(List<ContentId> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        List<String> idValues = ids.stream().map(ContentId::getValue).toList();
        QueryWrapper<ContentDO> wrapper = new QueryWrapper<>();
        wrapper.in("id", idValues);
        wrapper.eq("deleted", Boolean.FALSE);
        return contentMapper.selectList(wrapper).stream().map(dataObject -> contentAssembler.toDomain(dataObject,
                contentTagMapper.selectTagIdsByContentId(dataObject.getId()))).toList();
    }

    @Override
    public PageResult<Content> findPage(int page, int size, String keyword, String type, List<String> tagIds,
            String ownerId) {
        Page<ContentDO> mpPage = new Page<>(page, size);
        QueryWrapper<ContentDO> wrapper = new QueryWrapper<>();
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
        mpPage = contentMapper.selectPage(mpPage, wrapper);
        List<Content> records = mpPage.getRecords().stream().map(dataObject -> contentAssembler.toDomain(dataObject,
                contentTagMapper.selectTagIdsByContentId(dataObject.getId()))).toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

    @Override
    public List<Content> findByTitleLike(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        QueryWrapper<ContentDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        String kw = "%" + keyword + "%";
        wrapper.apply("title ILIKE {0}", kw);
        wrapper.orderByDesc("updated_at");
        return contentMapper.selectList(wrapper).stream().map(dataObject -> contentAssembler.toDomain(dataObject,
                contentTagMapper.selectTagIdsByContentId(dataObject.getId()))).toList();
    }

    @Override
    public PageResult<Content> findPublicPage(int page, int size, String keyword, String type,
            List<String> tagIds) {
        Page<ContentDO> mpPage = new Page<>(page, size);
        QueryWrapper<ContentDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        // 匿名公开只读语义：仅已发布且公开可见
        wrapper.eq("status", ContentStatus.PUBLISHED.name());
        wrapper.eq("visibility", Visibility.PUBLIC.name());
        if (type != null && !type.isBlank()) {
            wrapper.eq("type", type);
        }
        if (keyword != null && !keyword.isBlank()) {
            // PG ILIKE：大小写不敏感；全文检索覆盖标题/摘要/正文
            String kw = "%" + keyword + "%";
            wrapper.and(w -> w.apply("title ILIKE {0}", kw).or().apply("summary ILIKE {0}", kw)
                    .or().apply("body ILIKE {0}", kw));
        }
        if (tagIds != null && !tagIds.isEmpty()) {
            List<String> contentIds = contentTagMapper.selectContentIdsByTagIds(tagIds);
            if (contentIds.isEmpty()) {
                return new PageResult<>(List.of(), 0, page, size);
            }
            wrapper.in("id", contentIds);
        }
        // 公开口径按热度优先，同热度则按更新时间倒序
        wrapper.orderByDesc("heat_score", "updated_at");
        mpPage = contentMapper.selectPage(mpPage, wrapper);
        List<Content> records = mpPage.getRecords().stream().map(dataObject -> contentAssembler.toDomain(dataObject,
                contentTagMapper.selectTagIdsByContentId(dataObject.getId()))).toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

}
