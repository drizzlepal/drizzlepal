package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.PermissionResourceRelationDO;

@Mapper
public interface PermissionResourceMapper extends InfrastructureMapper<PermissionResourceRelationDO> {

    @Insert("""
            insert into permission_resources(permission_id, resource_id, created_at)
            values (#{relation.permissionId}, #{relation.resourceId}, #{relation.createdAt})
            """)
    int insert(@Param("relation") PermissionResourceRelationDO relation);

    @Delete("delete from permission_resources where permission_id = #{permissionId}")
    int deleteByPermissionId(@Param("permissionId") String permissionId);

    @Select("select resource_id from permission_resources where permission_id = #{permissionId}")
    List<String> selectResourceIdsByPermissionId(@Param("permissionId") String permissionId);

}
