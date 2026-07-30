package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.domains.auth.domain.model.aggregate.Resource;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.ResourceAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.ResourceDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.ResourceMapper;
import com.drizzlepal.domains.auth.domain.repository.ResourceRepository;

@Repository
public class ResourceRepositoryImpl implements ResourceRepository {

    private final ResourceMapper resourceMapper;

    public ResourceRepositoryImpl(ResourceMapper resourceMapper) {
        this.resourceMapper = resourceMapper;
    }

    @Override
    public Resource save(Resource resource) {
        ResourceDO resourceDO = ResourceAssembler.toDO(resource);
        ResourceDO existed = resourceMapper.selectById(resourceDO.getId());
        LocalDateTime now = LocalDateTime.now();
        if (existed == null) {
            resourceDO.setCreatedAt(now);
            resourceDO.setUpdatedAt(now);
            resourceDO.setDeleted(Boolean.FALSE);
            resourceMapper.insert(resourceDO);
        } else {
            resourceDO.setCreatedAt(existed.getCreatedAt());
            resourceDO.setUpdatedAt(now);
            resourceDO.setDeleted(existed.getDeleted());
            resourceMapper.updateById(resourceDO);
        }
        return resource;
    }

    @Override
    public Optional<Resource> findById(ResourceId resourceId) {
        ResourceDO resourceDO = resourceMapper.selectById(resourceId.getValue());
        if (resourceDO == null || Boolean.TRUE.equals(resourceDO.getDeleted())) {
            return Optional.empty();
        }
        return Optional.of(ResourceAssembler.toDomain(resourceDO));
    }

    @Override
    public List<Resource> findAll() {
        return resourceMapper.selectList(new QueryWrapper<ResourceDO>().eq("deleted", Boolean.FALSE)).stream()
                .map(ResourceAssembler::toDomain).toList();
    }

    @Override
    public void deleteById(ResourceId resourceId) {
        ResourceDO resourceDO = new ResourceDO();
        resourceDO.setId(resourceId.getValue());
        resourceDO.setDeleted(Boolean.TRUE);
        resourceDO.setUpdatedAt(LocalDateTime.now());
        resourceMapper.updateById(resourceDO);
    }

}
