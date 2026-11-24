package com.drizzlepal.domains.resume.infrastructure.persistence.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeSkillRelInfraDataObj;

/** 简历-技能关联 Mapper（原生 SQL，先删后插）。 */
@Mapper
public interface ResumeSkillRelInfraMapper extends InfrastructureMapper<Object> {

    /** 插入记录。 */
    @Insert("""
            insert into resume.resume_skill_rel(resume_id, skill_id, sort, created_at)
            values (#{relation.resumeId}, #{relation.skillId}, #{relation.sort}, #{relation.createdAt})
            """)
    int insert(@Param("relation") ResumeSkillRelInfraDataObj relation);
    /** 按简历ID删除。 */

    @Delete("delete from resume.resume_skill_rel where resume_id = #{resumeId}")
    int deleteByResumeId(@Param("resumeId") String resumeId);
    /** 按技能ID删除。 */

    @Delete("delete from resume.resume_skill_rel where skill_id = #{skillId}")
    int deleteBySkillId(@Param("skillId") String skillId);
    /** 按简历ID查询技能ID列表。 */

    @Select("select skill_id from resume.resume_skill_rel where resume_id = #{resumeId} order by sort, created_at")
    List<String> selectSkillIdsByResumeId(@Param("resumeId") String resumeId);

    /** 按简历ID列表查询。 */
    @Select("""
            <script>
            select resume_id, skill_id from resume.resume_skill_rel where resume_id in
            <foreach collection="resumeIds" item="resumeId" open="(" separator="," close=")">#{resumeId}</foreach>
            order by sort, created_at
            </script>
            """)
    List<ResumeSkillRelInfraDataObj> selectByResumeIds(@Param("resumeIds") List<String> resumeIds);

}
