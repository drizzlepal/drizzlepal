package com.drizzlepal.domains.auth.infrastructure.persistence.query;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.auth.application.model.DomainApplicationPage;
import com.drizzlepal.domains.auth.application.query.UserQuery;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.UserAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserRoleMapper;

@Component
public class UserQueryImpl implements UserQuery {

    private final UserMapper userMapper;

    private final UserRoleMapper userRoleMapper;

    public UserQueryImpl(UserMapper userMapper, UserRoleMapper userRoleMapper) {
        this.userMapper = userMapper;
        this.userRoleMapper = userRoleMapper;
    }

    @Override
    public DomainApplicationPage<User> findPage(int page, int size, String keyword) {
        Page<UserDO> mpPage = new Page<>(page, size);
        QueryWrapper<UserDO> wrapper = new QueryWrapper<UserDO>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("username", keyword);
        }
        wrapper.orderByAsc("created_at");
        mpPage = userMapper.selectPage(mpPage, wrapper);
        List<User> records = new ArrayList<>();
        for (UserDO userDO : mpPage.getRecords()) {
            List<String> roleIds = userRoleMapper.selectRoleIdsByUserId(userDO.getId());
            records.add(UserAssembler.toDomain(userDO, roleIds));
        }
        return new DomainApplicationPage<>(records, mpPage.getTotal(), page, size);
    }

}
