package com.drizzlepal.domains.content.infrastructure.persistence.repository;

import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.drizzlepal.domains.content.domain.model.valueobject.ContentShare;
import com.drizzlepal.domains.content.domain.repository.ContentShareRepository;
import com.drizzlepal.domains.content.infrastructure.persistence.assembler.ContentShareAssembler;
import com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentShareMapper;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentShareDO;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class ContentShareRepositoryImpl extends BaseMybatisPlusRepository<ContentShareMapper, ContentShareDO>
        implements
            ContentShareRepository {

    private final ContentShareMapper contentShareMapper;

    private final ContentShareAssembler contentShareAssembler;

    public ContentShareRepositoryImpl(ContentShareMapper contentShareMapper,
            ContentShareAssembler contentShareAssembler) {
        super(contentShareMapper);

        this.contentShareMapper = contentShareMapper;
        this.contentShareAssembler = contentShareAssembler;
    }

    @Override
    public ContentShare save(ContentShare share) {
        contentShareMapper.insert(contentShareAssembler.toDataObject(share));
        return share;
    }

    @Override
    public Optional<ContentShare> findByToken(String token) {
        return Optional.ofNullable(contentShareMapper.selectById(token)).map(contentShareAssembler::toDomain);
    }

}
