package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.domain.repository.UserRepository;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.UserAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserRoleRelationDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserRoleMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class UserRepositoryImpl extends BaseMybatisPlusRepository<UserMapper, UserDO> implements UserRepository {

    private final UserRoleMapper userRoleMapper;
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造 用户仓储实现。
     *
     * @param userMapper
     *        用户 Mapper
     * @param userRoleMapper
     *        用户角色关系 Mapper
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public UserRepositoryImpl(UserMapper userMapper, UserRoleMapper userRoleMapper,
            TokenContextProvider tokenContextProvider) {
        super(userMapper);
        this.userRoleMapper = userRoleMapper;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public User save(User user) {
        UserDO userDO = UserAssembler.toDO(user);
        saveOrUpdate(userDO);
        userRoleMapper.deleteByUserId(userDO.getId());
        LocalDateTime now = LocalDateTime.now();
        Set<RoleId> roleIds = user.getRoleIds() == null ? new LinkedHashSet<>() : user.getRoleIds();
        for (RoleId roleId : roleIds) {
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
    public Optional<User> findById(UserId userId) {
        return findActiveById(userId.getValue())
                .map(userDO -> UserAssembler.toDomain(userDO, userRoleMapper.selectRoleIdsByUserId(userDO.getId())));
    }

    @Override
    public Optional<User> findByUsernameOrId(String identifier) {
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
    public void deleteById(UserId userId) {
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

}
