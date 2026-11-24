package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserOrganizationRelationInfraDataObj;

public interface UserOrganizationInfraMapper extends InfrastructureMapper<UserOrganizationRelationInfraDataObj> {

    /** 插入记录。 */
    @Insert("INSERT INTO auth.user_organizations (user_id, organization_id, is_primary, created_at) "
            + "VALUES (#{userId}, #{organizationId}, #{isPrimary}, #{createdAt})")
    int insert(UserOrganizationRelationInfraDataObj relation);
    /** 按用户ID删除。 */

    @Delete("DELETE FROM auth.user_organizations WHERE user_id = #{userId}")
    void deleteByUserId(@Param("userId") String userId);
    /** 按用户ID查询组织ID列表。 */

    @Select("SELECT organization_id FROM auth.user_organizations WHERE user_id = #{userId} ORDER BY is_primary DESC")
    List<String> selectOrganizationIdsByUserId(@Param("userId") String userId);

}
