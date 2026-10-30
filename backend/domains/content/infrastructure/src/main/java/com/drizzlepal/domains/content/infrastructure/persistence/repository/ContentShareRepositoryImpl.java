package com.drizzlepal.domains.content.infrastructure.persistence.repository;

import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.drizzlepal.domains.content.domain.model.valueobject.ContentShareDomainValueObj;
import com.drizzlepal.domains.content.domain.repository.ContentShareRepositoryDomainRepository;
import com.drizzlepal.domains.content.infrastructure.assembler.ContentShareAssembler;
import com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentShareMapper;

@Repository
public class ContentShareRepositoryImpl implements ContentShareRepositoryDomainRepository {

    private final ContentShareMapper contentShareMapper;

    private final ContentShareAssembler contentShareAssembler;

    public ContentShareRepositoryImpl(ContentShareMapper contentShareMapper,
            ContentShareAssembler contentShareAssembler) {
        this.contentShareMapper = contentShareMapper;
        this.contentShareAssembler = contentShareAssembler;
    }

    @Override
    public ContentShareDomainValueObj save(ContentShareDomainValueObj share) {
        contentShareMapper.insert(contentShareAssembler.toDataObject(share));
        return share;
    }

    @Override
    public Optional<ContentShareDomainValueObj> findByToken(String token) {
        return Optional.ofNullable(contentShareMapper.selectById(token)).map(contentShareAssembler::toDomain);
    }

}
