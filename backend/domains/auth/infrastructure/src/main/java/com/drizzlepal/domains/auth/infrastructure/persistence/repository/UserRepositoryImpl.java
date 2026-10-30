package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.auth.domain.model.aggregate.UserDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.UserRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.assembler.UserAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserRoleRelationDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserRoleMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class UserRepositoryImpl extends BaseMybatisPlusRepository<UserMapper, UserDO> implements UserRepositoryDomainRepository {

    private final UserRoleMapper userRoleMapper;
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造 用户仓储实现。
     *
     * @param userMapper           用户 Mapper
     * @param userRoleMapper       用户角色关系 Mapper
     * @param tokenContextProvider 令牌上下文提供者
     */
    public UserRepositoryImpl(UserMapper userMapper, UserRoleMapper userRoleMapper,
            TokenContextProvider tokenContextProvider) {
        super(userMapper);
        this.userRoleMapper = userRoleMapper;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public UserDomainAggregate save(UserDomainAggregate user) {
        UserDO userDO = UserAssembler.toDO(user);
        saveOrUpdate(userDO);
        userRoleMapper.deleteByUserId(userDO.getId());
        LocalDateTime now = LocalDateTime.now();
        Set<RoleIdDomainValueObj> roleIds = user.getRoleIds() == null ? new LinkedHashSet<>() : user.getRoleIds();
        for (RoleIdDomainValueObj roleId : roleIds) {
            UserRoleRelationDO relationDO = new UserRoleRelationDO();
            relationDO.setUserId(userDO.getId());
            relationDO.setRoleId(roleId.getValue());
            relationDO.setCreatedAt(now);
            userRoleMapper.insert(relationDO);
        }
        user.setCreatedAt(userDO.getCreatedAt());
        user.setUpdatedAt(userDO.getUpdatedAt());
        user.setCreatedBy(userDO.getCreatedBy());
        user.setUpdatedBy(userDO.getUpdatedBy());
        return user;
    }

    @Override
    public Optional<UserDomainAggregate> findById(UserIdDomainValueObj userId) {
        return findActiveById(userId.getValue())
                .map(userDO -> UserAssembler.toDomain(userDO, userRoleMapper.selectRoleIdsByUserId(userDO.getId())));
    }

    @Override
    public Optional<UserDomainAggregate> findByUsernameOrId(String identifier) {
        UserDO userDO = mapper.selectByUsernameOrId(identifier);
        if (userDO == null || Boolean.TRUE.equals(userDO.getDeleted())) {
            return Optional.empty();
        }
        List<String> roleIds = userRoleMapper.selectRoleIdsByUserId(userDO.getId());
        return Optional.of(UserAssembler.toDomain(userDO, roleIds));
    }

    @Override
    public boolean existsByUsername(String username) {
        return mapper.selectCount(new LambdaQueryWrapper<UserDO>().eq(UserDO::getUsername, username)
                .eq(UserDO::getDeleted, Boolean.FALSE)) > 0;
    }

    @Override
    public void deleteById(UserIdDomainValueObj userId) {
        findById(userId).ifPresent(user -> {
            user.markDeleted(tokenContextProvider.getUserId().orElse(null));
            UserDO userDO = new UserDO();
            userDO.setId(user.getId().getValue());
            userDO.setDeletedBy(user.getDeletedBy());
            userDO.setDeletedAt(user.getDeletedAt());
            softDeleteById(userDO);
        });
    }

    @Override
    protected void beforeCreate(UserDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(UserDO existed, UserDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
        current.setBuiltIn(existed.getBuiltIn());
    }

    @Override
    public PageResult<UserDomainAggregate> findPage(int page, int size, String keyword) {
        return findPage(page, size, keyword, null);
    }

    @Override
    public PageResult<UserDomainAggregate> findPage(int page, int size, String keyword, String ownerUserId) {
        Page<UserDO> mpPage = new Page<>(page, size);
        QueryWrapper<UserDO> wrapper = new QueryWrapper<UserDO>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (ownerUserId != null && !ownerUserId.isBlank()) {
            wrapper.eq("id", ownerUserId);
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("username", keyword);
        }
        wrapper.orderByAsc("created_at");
        mpPage = mapper.selectPage(mpPage, wrapper);
        List<UserDomainAggregate> records = new ArrayList<>();
        for (UserDO userDO : mpPage.getRecords()) {
            List<String> roleIds = userRoleMapper.selectRoleIdsByUserId(userDO.getId());
            records.add(UserAssembler.toDomain(userDO, roleIds));
        }
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

    @Override
    public List<UserDomainAggregate> findByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        QueryWrapper<UserDO> wrapper = new QueryWrapper<UserDO>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.in("id", ids);
        List<UserDomainAggregate> records = new ArrayList<>();
        for (UserDO userDO : mapper.selectList(wrapper)) {
            records.add(UserAssembler.toDomain(userDO, List.of()));
        }
        return records;
    }

}
