package com.drizzlepal.domains.content.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.drizzlepal.domains.content.domain.model.valueobject.ContentShareDomainValueObj;
import com.drizzlepal.domains.content.domain.repository.ContentShareRepositoryDomainRepository;
import com.drizzlepal.domains.content.infrastructure.assembler.ContentShareInfraAssembler;
import com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentShareInfraMapper;

@Repository
public class ContentShareInfraRepository implements ContentShareRepositoryDomainRepository, InfrastructureRepository {

    /** 内容分享 Mapper。 */
    private final ContentShareInfraMapper contentShareMapper;

    /** 内容分享装配器。 */
    private final ContentShareInfraAssembler contentShareAssembler;

    /** 构造ContentShareInfraRepository。 */
    public ContentShareInfraRepository(ContentShareInfraMapper contentShareMapper,
            ContentShareInfraAssembler contentShareAssembler) {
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
