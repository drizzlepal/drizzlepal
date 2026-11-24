package com.drizzlepal.domains.resume.infrastructure.persistence.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeProjectRelInfraDataObj;

/** 简历-项目经历关联 Mapper（原生 SQL，先删后插）。 */
@Mapper
public interface ResumeProjectRelInfraMapper extends InfrastructureMapper<Object> {

    /** 插入记录。 */
    @Insert("""
            insert into resume.resume_project_rel(resume_id, project_id, sort, created_at)
            values (#{relation.resumeId}, #{relation.projectId}, #{relation.sort}, #{relation.createdAt})
            """)
    int insert(@Param("relation") ResumeProjectRelInfraDataObj relation);
    /** 按简历ID删除。 */

    @Delete("delete from resume.resume_project_rel where resume_id = #{resumeId}")
    int deleteByResumeId(@Param("resumeId") String resumeId);
    /** 按项目ID删除。 */

    @Delete("delete from resume.resume_project_rel where project_id = #{projectId}")
    int deleteByProjectId(@Param("projectId") String projectId);
    /** 按简历ID查询项目ID列表。 */

    @Select("select project_id from resume.resume_project_rel where resume_id = #{resumeId} order by sort, created_at")
    List<String> selectProjectIdsByResumeId(@Param("resumeId") String resumeId);

    /** 按简历ID列表查询。 */
    @Select("""
            <script>
            select resume_id, project_id from resume.resume_project_rel where resume_id in
            <foreach collection="resumeIds" item="resumeId" open="(" separator="," close=")">#{resumeId}</foreach>
            order by sort, created_at
            </script>
            """)
    List<ResumeProjectRelInfraDataObj> selectByResumeIds(@Param("resumeIds") List<String> resumeIds);

}
