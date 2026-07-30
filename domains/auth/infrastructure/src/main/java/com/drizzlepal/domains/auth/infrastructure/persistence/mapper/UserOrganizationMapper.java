package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserOrganizationRelationDO;

public interface UserOrganizationMapper {

    @Insert("INSERT INTO auth_user_organization (user_id, organization_id, is_primary, created_at) "
            + "VALUES (#{userId}, #{organizationId}, #{isPrimary}, #{createdAt})")
    void insert(UserOrganizationRelationDO relation);

    @Delete("DELETE FROM auth_user_organization WHERE user_id = #{userId}")
    void deleteByUserId(@Param("userId") String userId);

    @Select("SELECT organization_id FROM auth_user_organization WHERE user_id = #{userId} ORDER BY is_primary DESC")
    List<String> selectOrganizationIdsByUserId(@Param("userId") String userId);

}
