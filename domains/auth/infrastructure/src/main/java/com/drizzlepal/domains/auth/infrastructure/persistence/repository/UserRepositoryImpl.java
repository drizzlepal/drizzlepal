package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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

    public UserRepositoryImpl(UserMapper userMapper, UserRoleMapper userRoleMapper) {
        super(userMapper);
        this.userRoleMapper = userRoleMapper;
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
        return user;
    }

    @Override
    public Optional<User> findById(UserId userId) {
        return findActiveById(userId.getValue())
                .map(userDO -> UserAssembler.toDomain(userDO, userRoleMapper.selectRoleIdsByUserId(userDO.getId())));
    }

    @Override
    public Optional<User> findByUsername(String username) {
        UserDO userDO = mapper.selectByUsername(username);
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
        UserDO userDO = new UserDO();
        userDO.setId(userId.getValue());
        softDeleteById(userDO);
    }

}
