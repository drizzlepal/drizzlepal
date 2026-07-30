package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.UserAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserRoleRelationDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserRoleMapper;
import com.drizzlepal.domains.auth.domain.repository.UserRepository;

@Repository
public class UserRepositoryImpl implements UserRepository {

    private final UserMapper userMapper;

    private final UserRoleMapper userRoleMapper;

    public UserRepositoryImpl(UserMapper userMapper, UserRoleMapper userRoleMapper) {
        this.userMapper = userMapper;
        this.userRoleMapper = userRoleMapper;
    }

    @Override
    public User save(User user) {
        UserDO userDO = UserAssembler.toDO(user);
        UserDO existed = userMapper.selectById(userDO.getId());
        LocalDateTime now = LocalDateTime.now();
        if (existed == null) {
            userDO.setCreatedAt(now);
            userDO.setUpdatedAt(now);
            userDO.setDeleted(Boolean.FALSE);
            userMapper.insert(userDO);
        } else {
            userDO.setCreatedAt(existed.getCreatedAt());
            userDO.setUpdatedAt(now);
            userDO.setDeleted(existed.getDeleted());
            userMapper.updateById(userDO);
        }
        userRoleMapper.deleteByUserId(userDO.getId());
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
        UserDO userDO = userMapper.selectById(userId.getValue());
        if (userDO == null || Boolean.TRUE.equals(userDO.getDeleted())) {
            return Optional.empty();
        }
        List<String> roleIds = userRoleMapper.selectRoleIdsByUserId(userDO.getId());
        return Optional.of(UserAssembler.toDomain(userDO, roleIds));
    }

    @Override
    public Optional<User> findByUsername(String username) {
        UserDO userDO = userMapper.selectByUsername(username);
        if (userDO == null || Boolean.TRUE.equals(userDO.getDeleted())) {
            return Optional.empty();
        }
        List<String> roleIds = userRoleMapper.selectRoleIdsByUserId(userDO.getId());
        return Optional.of(UserAssembler.toDomain(userDO, roleIds));
    }

    @Override
    public boolean existsByUsername(String username) {
        return userMapper.selectCount(new LambdaQueryWrapper<UserDO>().eq(s -> s.getUsername(), username)
                .eq(s -> s.getDeleted(), Boolean.FALSE)) > 0;
    }

    @Override
    public void deleteById(UserId userId) {
        UserDO userDO = new UserDO();
        userDO.setId(userId.getValue());
        userDO.setDeleted(Boolean.TRUE);
        userDO.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(userDO);
    }

}
