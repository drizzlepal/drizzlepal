package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RolePermissionRelationInfraDataObj;

@Mapper
public interface RolePermissionInfraMapper extends InfrastructureMapper<RolePermissionRelationInfraDataObj> {

    /** 插入记录。 */
    @Insert("""
            insert into auth.role_permissions(role_id, permission_id, created_at)
            values (#{relation.roleId}, #{relation.permissionId}, #{relation.createdAt})
            """)
    int insert(@Param("relation") RolePermissionRelationInfraDataObj relation);
    /** 按角色ID删除。 */

    @Delete("delete from auth.role_permissions where role_id = #{roleId}")
    int deleteByRoleId(@Param("roleId") String roleId);
    /** 按角色ID查询权限ID列表。 */

    @Select("select permission_id from auth.role_permissions where role_id = #{roleId}")
    List<String> selectPermissionIdsByRoleId(@Param("roleId") String roleId);

}
