package com.drizzlepal.domains.resume.infrastructure.persistence.mapper;

import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeAttachmentInfraDataObj;
import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

import java.util.List;
import java.util.Set;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ResumeAttachmentInfraMapper extends InfrastructureMapper<ResumeAttachmentInfraDataObj> {

    /**
     * 根据简历 ID 查找附件列表。
     */
    @Select("select * from resume.resume_attachment where resume_id = #{resumeId} and deleted = false order by created_at desc")
    List<ResumeAttachmentInfraDataObj> selectByResumeId(@Param("resumeId") String resumeId);

    /**
     * 根据简历 ID 和 MIME 类型查找附件列表。
     */
    @Select("""
            <script>
            select * from resume.resume_attachment
            where resume_id = #{resumeId} and deleted = false
            <if test="mimeTypes != null and !mimeTypes.isEmpty()">
                and mime_type in
                <foreach collection="mimeTypes" item="mimeType" open="(" separator="," close=")">#{mimeType}</foreach>
            </if>
            order by created_at desc
            </script>
            """)
    List<ResumeAttachmentInfraDataObj> selectByResumeIdAndMimeTypes(
            @Param("resumeId") String resumeId,
            @Param("mimeTypes") Set<String> mimeTypes);

    /**
     * 根据 PDF 附件 ID 查找源附件列表。
     */
    @Select("select * from resume.resume_attachment where pdf_attachment_id = #{pdfAttachmentId} and deleted = false")
    List<ResumeAttachmentInfraDataObj> selectByPdfAttachmentId(@Param("pdfAttachmentId") String pdfAttachmentId);

    /**
     * 更新归档状态。
     */
    int updateArchivedStatus(@Param("id") String id, @Param("archived") Boolean archived,
            @Param("archivedAt") java.time.LocalDateTime archivedAt,
            @Param("purgeAt") java.time.LocalDateTime purgeAt);

    /**
     * 更新 PDF 关联 ID。
     */
    int updatePdfAttachmentId(@Param("id") String id, @Param("pdfAttachmentId") String pdfAttachmentId);

    /**
     * 管理端分页查询。
     */
    @Select("""
            <script>
            select * from resume.resume_attachment
            where deleted = false
            <if test="keyword != null and keyword != ''">
                and (file_name like #{keywordLike} or resume_id in
                    (select id from resume.resume where name like #{keywordLike} and deleted = false))
            </if>
            <if test="kind != null and kind != ''">
                and kind = #{kind}
            </if>
            <if test="archived != null">
                and archived = #{archived}
            </if>
            <if test="resumeIds != null and !resumeIds.isEmpty()">
                and resume_id in
                <foreach collection="resumeIds" item="id" open="(" separator="," close=")">#{id}</foreach>
            </if>
            order by created_at desc
            limit #{size} offset #{offset}
            </script>
            """)
    List<ResumeAttachmentInfraDataObj> selectPage(@Param("offset") int offset, @Param("size") int size,
            @Param("keyword") String keyword, @Param("keywordLike") String keywordLike,
            @Param("kind") String kind, @Param("archived") Boolean archived,
            @Param("resumeIds") Set<String> resumeIds);

    /**
     * 管理端统计总数。
     */
    @Select("""
            <script>
            select count(*) from resume.resume_attachment
            where deleted = false
            <if test="keyword != null and keyword != ''">
                and (file_name like #{keywordLike} or resume_id in
                    (select id from resume.resume where name like #{keywordLike} and deleted = false))
            </if>
            <if test="kind != null and kind != ''">
                and kind = #{kind}
            </if>
            <if test="archived != null">
                and archived = #{archived}
            </if>
            <if test="resumeIds != null and !resumeIds.isEmpty()">
                and resume_id in
                <foreach collection="resumeIds" item="id" open="(" separator="," close=")">#{id}</foreach>
            </if>
            </script>
            """)
    long countPage(@Param("keyword") String keyword, @Param("keywordLike") String keywordLike,
            @Param("kind") String kind, @Param("archived") Boolean archived,
            @Param("resumeIds") Set<String> resumeIds);

}