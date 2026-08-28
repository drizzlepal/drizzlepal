package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserOrganizationRelationDO;

public interface UserOrganizationMapper extends InfrastructureMapper<UserOrganizationRelationDO> {

    @Insert("INSERT INTO user_organizations (user_id, organization_id, is_primary, created_at) "
            + "VALUES (#{userId}, #{organizationId}, #{isPrimary}, #{createdAt})")
    int insert(UserOrganizationRelationDO relation);

    @Delete("DELETE FROM user_organizations WHERE user_id = #{userId}")
    void deleteByUserId(@Param("userId") String userId);

    @Select("SELECT organization_id FROM user_organizations WHERE user_id = #{userId} ORDER BY is_primary DESC")
    List<String> selectOrganizationIdsByUserId(@Param("userId") String userId);

}
