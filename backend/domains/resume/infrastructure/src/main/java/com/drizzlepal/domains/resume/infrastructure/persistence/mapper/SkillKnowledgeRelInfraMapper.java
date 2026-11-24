package com.drizzlepal.domains.resume.infrastructure.persistence.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.SkillKnowledgeRelInfraDataObj;

/** 技能-知识条目关联 Mapper（原生 SQL，先删后插）。 */
@Mapper
public interface SkillKnowledgeRelInfraMapper extends InfrastructureMapper<Object> {

    /** 插入记录。 */
    @Insert("""
            insert into resume.skill_knowledge_rel(skill_id, knowledge_id, created_at)
            values (#{relation.skillId}, #{relation.knowledgeId}, #{relation.createdAt})
            """)
    int insert(@Param("relation") SkillKnowledgeRelInfraDataObj relation);
    /** 按技能ID删除。 */

    @Delete("delete from resume.skill_knowledge_rel where skill_id = #{skillId}")
    int deleteBySkillId(@Param("skillId") String skillId);
    /** 按知识ID删除。 */

    @Delete("delete from resume.skill_knowledge_rel where knowledge_id = #{knowledgeId}")
    int deleteByKnowledgeId(@Param("knowledgeId") String knowledgeId);
    /** 按技能ID查询知识ID列表。 */

    @Select("select knowledge_id from resume.skill_knowledge_rel where skill_id = #{skillId} order by created_at")
    List<String> selectKnowledgeIdsBySkillId(@Param("skillId") String skillId);
    /** 按知识ID查询技能ID列表。 */

    @Select("select skill_id from resume.skill_knowledge_rel where knowledge_id = #{knowledgeId} order by created_at")
    List<String> selectSkillIdsByKnowledgeId(@Param("knowledgeId") String knowledgeId);

    /** 按技能ID列表查询。 */
    @Select("""
            <script>
            select skill_id, knowledge_id from resume.skill_knowledge_rel where skill_id in
            <foreach collection="skillIds" item="skillId" open="(" separator="," close=")">#{skillId}</foreach>
            order by created_at
            </script>
            """)
    List<SkillKnowledgeRelInfraDataObj> selectBySkillIds(@Param("skillIds") List<String> skillIds);

    /** 按知识ID列表查询。 */
    @Select("""
            <script>
            select skill_id, knowledge_id from resume.skill_knowledge_rel where knowledge_id in
            <foreach collection="knowledgeIds" item="knowledgeId"
                open="(" separator="," close=")">#{knowledgeId}</foreach>
            order by created_at
            </script>
            """)
    List<SkillKnowledgeRelInfraDataObj> selectByKnowledgeIds(@Param("knowledgeIds") List<String> knowledgeIds);

}
