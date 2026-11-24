package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.PermissionResourceRelationInfraDataObj;

@Mapper
public interface PermissionResourceInfraMapper extends InfrastructureMapper<PermissionResourceRelationInfraDataObj> {

    /** 插入记录。 */
    @Insert("""
            insert into auth.permission_resources(permission_id, resource_id, created_at)
            values (#{relation.permissionId}, #{relation.resourceId}, #{relation.createdAt})
            """)
    int insert(@Param("relation") PermissionResourceRelationInfraDataObj relation);
    /** 按权限ID删除。 */

    @Delete("delete from auth.permission_resources where permission_id = #{permissionId}")
    int deleteByPermissionId(@Param("permissionId") String permissionId);
    /** 按权限ID查询资源ID列表。 */

    @Select("select resource_id from auth.permission_resources where permission_id = #{permissionId}")
    List<String> selectResourceIdsByPermissionId(@Param("permissionId") String permissionId);

}
