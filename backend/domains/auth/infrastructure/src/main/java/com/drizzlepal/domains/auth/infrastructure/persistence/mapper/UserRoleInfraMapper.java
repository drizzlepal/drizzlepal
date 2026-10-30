package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserRoleRelationInfraDataObj;

@Mapper
public  interface UserRoleInfraMapper extends InfrastructureMapper<UserRoleRelationInfraDataObj> {

    @Insert("""
            insert into user_roles(user_id, role_id, created_at)
            values (#{relation.userId}, #{relation.roleId}, #{relation.createdAt})
            """)
    int insert(@Param("relation") UserRoleRelationInfraDataObj relation);

    @Delete("delete from user_roles where user_id = #{userId}")
    int deleteByUserId(@Param("userId") String userId);

    @Select("select role_id from user_roles where user_id = #{userId}")
    List<String> selectRoleIdsByUserId(@Param("userId") String userId);

}
