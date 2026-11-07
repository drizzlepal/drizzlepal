package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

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
import com.drizzlepal.domains.auth.infrastructure.assembler.UserInfraAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserRoleRelationInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserRoleInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class UserInfraRepository extends BaseMybatisPlusRepository<UserInfraMapper, UserInfraDataObj>
        implements UserRepositoryDomainRepository, InfrastructureRepository {

    /** 用户角色关系 Mapper。 */
    private final UserRoleInfraMapper userRoleMapper;

    /** 令牌上下文提供者（用于审计操作人）。 */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造 用户仓储实现。
     *
     * @param userMapper           用户 Mapper
     * @param userRoleMapper       用户角色关系 Mapper
     * @param tokenContextProvider 令牌上下文提供者
     */
    public UserInfraRepository(UserInfraMapper userMapper, UserRoleInfraMapper userRoleMapper,
            TokenContextProvider tokenContextProvider) {
        super(userMapper);
        this.userRoleMapper = userRoleMapper;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public UserDomainAggregate save(UserDomainAggregate user) {
        UserInfraDataObj userDO = UserInfraAssembler.toDO(user);
        saveOrUpdate(userDO);
        userRoleMapper.deleteByUserId(userDO.getId());
        LocalDateTime now = LocalDateTime.now();
        Set<RoleIdDomainValueObj> roleIds = user.getRoleIds() == null ? new LinkedHashSet<>() : user.getRoleIds();
        for (RoleIdDomainValueObj roleId : roleIds) {
            UserRoleRelationInfraDataObj relationDO = new UserRoleRelationInfraDataObj();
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
        return findActiveById(userId.getValue()).map(
                userDO -> UserInfraAssembler.toDomain(userDO, userRoleMapper.selectRoleIdsByUserId(userDO.getId())));
    }

    @Override
    public Optional<UserDomainAggregate> findByUsernameOrId(String identifier) {
        UserInfraDataObj userDO = mapper.selectByUsernameOrId(identifier);
        if (userDO == null || Boolean.TRUE.equals(userDO.getDeleted())) {
            return Optional.empty();
        }
        List<String> roleIds = userRoleMapper.selectRoleIdsByUserId(userDO.getId());
        return Optional.of(UserInfraAssembler.toDomain(userDO, roleIds));
    }

    @Override
    public boolean existsByUsername(String username) {
        return mapper.selectCount(new LambdaQueryWrapper<UserInfraDataObj>().eq(UserInfraDataObj::getUsername, username)
                .eq(UserInfraDataObj::getDeleted, Boolean.FALSE)) > 0;
    }

    @Override
    public void deleteById(UserIdDomainValueObj userId) {
        findById(userId).ifPresent(user -> {
            user.markDeleted(tokenContextProvider.getUserId().orElseGet(() -> null));
            UserInfraDataObj userDO = new UserInfraDataObj();
            userDO.setId(user.getId().getValue());
            userDO.setDeletedBy(user.getDeletedBy());
            userDO.setDeletedAt(user.getDeletedAt());
            softDeleteById(userDO);
        });
    }

    @Override
    protected void beforeCreate(UserInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(UserInfraDataObj existed, UserInfraDataObj current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElseGet(() -> null));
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
        Page<UserInfraDataObj> mpPage = new Page<>(page, size);
        QueryWrapper<UserInfraDataObj> wrapper = new QueryWrapper<UserInfraDataObj>();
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
        for (UserInfraDataObj userDO : mpPage.getRecords()) {
            List<String> roleIds = userRoleMapper.selectRoleIdsByUserId(userDO.getId());
            records.add(UserInfraAssembler.toDomain(userDO, roleIds));
        }
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

    @Override
    public List<UserDomainAggregate> findByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        QueryWrapper<UserInfraDataObj> wrapper = new QueryWrapper<UserInfraDataObj>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.in("id", ids);
        List<UserDomainAggregate> records = new ArrayList<>();
        for (UserInfraDataObj userDO : mapper.selectList(wrapper)) {
            records.add(UserInfraAssembler.toDomain(userDO, List.of()));
        }
        return records;
    }

}
