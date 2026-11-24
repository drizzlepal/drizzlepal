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
public interface UserRoleInfraMapper extends InfrastructureMapper<UserRoleRelationInfraDataObj> {

    /** 插入记录。 */
    @Insert("""
            insert into auth.user_roles(user_id, role_id, created_at)
            values (#{relation.userId}, #{relation.roleId}, #{relation.createdAt})
            """)
    int insert(@Param("relation") UserRoleRelationInfraDataObj relation);
    /** 按用户ID删除。 */

    @Delete("delete from auth.user_roles where user_id = #{userId}")
    int deleteByUserId(@Param("userId") String userId);
    /** 按用户ID查询角色ID列表。 */

    @Select("select role_id from auth.user_roles where user_id = #{userId}")
    List<String> selectRoleIdsByUserId(@Param("userId") String userId);

}
