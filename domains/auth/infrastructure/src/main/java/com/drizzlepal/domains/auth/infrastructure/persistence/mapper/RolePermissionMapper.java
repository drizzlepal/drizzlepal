package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RolePermissionRelationDO;

@Mapper
public interface RolePermissionMapper {

    @Insert("""
            insert into auth_role_permission(role_id, permission_id, created_at)
            values (#{relation.roleId}, #{relation.permissionId}, #{relation.createdAt})
            """)
    int insert(@Param("relation") RolePermissionRelationDO relation);

    @Delete("delete from auth_role_permission where role_id = #{roleId}")
    int deleteByRoleId(@Param("roleId") String roleId);

    @Select("select permission_id from auth_role_permission where role_id = #{roleId}")
    List<String> selectPermissionIdsByRoleId(@Param("roleId") String roleId);

}
