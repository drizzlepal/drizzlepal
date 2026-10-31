package com.drizzlepal.domains.content.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentRevisionDomainValueObj;
import com.drizzlepal.domains.content.domain.repository.ContentRevisionRepositoryDomainRepository;
import com.drizzlepal.domains.content.infrastructure.assembler.ContentRevisionInfraAssembler;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentRevisionInfraDataObj;
import com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentRevisionInfraMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class ContentRevisionInfraRepository
        extends
            BaseMybatisPlusRepository<ContentRevisionInfraMapper, ContentRevisionInfraDataObj>
        implements
            ContentRevisionRepositoryDomainRepository,
            InfrastructureRepository {

    private final ContentRevisionInfraMapper contentRevisionMapper;

    private final ContentRevisionInfraAssembler contentRevisionAssembler;

    /**
     * 构造 ContentRevisionInfraRepository。
     *
     * @param contentRevisionMapper
     *        内容修订 Mapper
     * @param contentRevisionAssembler
     *        内容修订装配器
     */
    public ContentRevisionInfraRepository(ContentRevisionInfraMapper contentRevisionMapper,
            ContentRevisionInfraAssembler contentRevisionAssembler) {
        super(contentRevisionMapper);

        this.contentRevisionMapper = contentRevisionMapper;
        this.contentRevisionAssembler = contentRevisionAssembler;
    }

    @Override
    public int nextRevNo(String contentId) {
        QueryWrapper<ContentRevisionInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("content_id", contentId);
        Integer maxRevNo = contentRevisionMapper.selectList(wrapper).stream().map(ContentRevisionInfraDataObj::getRevNo)
                .max(Integer::compareTo).orElse(0);
        return maxRevNo + 1;
    }

    @Override
    public void append(ContentRevisionDomainValueObj revision) {
        contentRevisionMapper.insert(contentRevisionAssembler.toDataObject(revision));
    }

    @Override
    public List<ContentRevisionDomainValueObj> findByContentId(String contentId) {
        QueryWrapper<ContentRevisionInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("content_id", contentId);
        wrapper.orderByAsc("rev_no");
        return contentRevisionMapper.selectList(wrapper).stream().map(contentRevisionAssembler::toDomain).toList();
    }

    @Override
    public ContentRevisionDomainValueObj findByIdAndRevNo(String contentId, int revNo) {
        QueryWrapper<ContentRevisionInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("content_id", contentId);
        wrapper.eq("rev_no", revNo);
        return contentRevisionAssembler.toDomain(contentRevisionMapper.selectOne(wrapper));
    }

}
