package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.domains.auth.domain.model.aggregate.Resource;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.repository.ResourceRepository;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.ResourceAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.ResourceDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.ResourceMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class ResourceRepositoryImpl extends BaseMybatisPlusRepository<ResourceMapper, ResourceDO>
        implements
            ResourceRepository {

    public ResourceRepositoryImpl(ResourceMapper resourceMapper) {
        super(resourceMapper);
    }

    @Override
    public Resource save(Resource resource) {
        saveOrUpdate(ResourceAssembler.toDO(resource));
        return resource;
    }

    @Override
    public Optional<Resource> findById(ResourceId resourceId) {
        return findActiveById(resourceId.getValue()).map(ResourceAssembler::toDomain);
    }

    @Override
    public List<Resource> findAll() {
        return mapper.selectList(new QueryWrapper<ResourceDO>().eq("deleted", Boolean.FALSE)).stream()
                .map(ResourceAssembler::toDomain).toList();
    }

    @Override
    public void deleteById(ResourceId resourceId) {
        ResourceDO resourceDO = new ResourceDO();
        resourceDO.setId(resourceId.getValue());
        softDeleteById(resourceDO);
    }

}
