package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserRoleRelationDO;

@Mapper
public interface UserRoleMapper {

    @Insert("""
            insert into auth_user_role(user_id, role_id, created_at)
            values (#{relation.userId}, #{relation.roleId}, #{relation.createdAt})
            """)
    int insert(@Param("relation") UserRoleRelationDO relation);

    @Delete("delete from auth_user_role where user_id = #{userId}")
    int deleteByUserId(@Param("userId") String userId);

    @Select("select role_id from auth_user_role where user_id = #{userId}")
    List<String> selectRoleIdsByUserId(@Param("userId") String userId);

}
