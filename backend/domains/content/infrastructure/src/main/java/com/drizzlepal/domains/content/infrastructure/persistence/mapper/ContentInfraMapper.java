package com.drizzlepal.domains.content.infrastructure.persistence.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentInfraDataObj;
import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

public interface ContentInfraMapper extends InfrastructureMapper<ContentInfraDataObj> {

    /**
     * 原子自增热度（阅览计数）。
     *
     * <p>
     * 只更新 heat_score 一列：不整行保存、不触碰 updated_at/updated_by，避免阅览热路径的写放大， 且 SQL
     * 端自增天然规避并发阅览的丢失更新；只对活跃内容生效（deleted = false）。
     * </p>
     *
     * @param id 内容标识
     * @return 受影响行数（活跃内容存在且未被删除时为 1）
     */
    @Update("""
            update content.content set heat_score = heat_score + 1
            where id = #{id} and deleted = false
            """)
    int incrementHeatScore(@Param("id") String id);

    /**
     * 在当前事务内尝试获取创建去重咨询锁（事务结束自动释放），串行化同一属主同一内容指纹的并发创建。
     *
     * @param lockKey 锁键（属主 + 内容指纹）
     * @return 是否成功获取锁（始终为 true，若已被持有则阻塞等待）
     */
    @Select("select pg_try_advisory_xact_lock(hashtextextended(#{lockKey}, 0))")
    Boolean acquireCreateDedupeLock(@Param("lockKey") String lockKey);

    /**
     * 登录用户阅览计数（「费曼学习法」排序的个性化指标）。
     *
     * <p>
     * UPSERT 原子写入：无记录则记 1 次，已有则自增并刷新最近阅览时间，规避并发阅览的丢失更新。
     * </p>
     *
     * @param userId    用户标识
     * @param contentId 内容标识
     * @return 受影响行数（恒为 1）
     */
    @Insert("""
            insert into content.content_user_read (user_id, content_id, read_count, last_read_at)
            values (#{userId}, #{contentId}, 1, CURRENT_TIMESTAMP)
            on conflict (user_id, content_id)
            do update set read_count = content_user_read.read_count + 1, last_read_at = CURRENT_TIMESTAMP
            """)
    int upsertUserRead(@Param("userId") String userId, @Param("contentId") String contentId);

    /**
     * 「费曼学习法」排序的公开内容分页：优先展示「未读或读得少、但内容丰富」的内容。
     * 阅读次数升序（越没看过越靠前），标签数降序（概念越丰富越靠前），同分按更新时间倒序。
     *
     * @param page       分页参数（由 MyBatis-Plus 分页插件拦截）
     * @param userId     当前登录用户（阅览次数按此维度统计）
     * @param keyword    关键字（标题/摘要/正文模糊匹配，可为 null）
     * @param contentIds 标签过滤命中的内容 ID（null 表示不过滤标签）
     * @return 排序后的公开内容分页
     */
    @Select("""
            <script>
            select c.* from content.content c
            left join (
                select content_id, count(*) as tag_count from content.content_tag group by content_id
            ) ct on ct.content_id = c.id
            left join content.content_user_read ur
                on ur.content_id = c.id and ur.user_id = #{userId}
            where c.deleted = false and c.status = 'PUBLISHED' and c.visibility = 'PUBLIC'
            <if test="keyword != null and keyword != ''">
                and (c.title ilike '%' || #{keyword} || '%'
                    or c.summary ilike '%' || #{keyword} || '%'
                    or c.body ilike '%' || #{keyword} || '%')
            </if>
            <if test="contentIds != null">
                and c.id in
                <foreach collection="contentIds" item="cid" open="(" separator="," close=")">#{cid}</foreach>
            </if>
            order by coalesce(ur.read_count, 0) asc, coalesce(ct.tag_count, 0) desc, c.updated_at desc
            </script>
            """)
    IPage<ContentInfraDataObj> selectPublicPageFeynman(Page<ContentInfraDataObj> page,
            @Param("userId") String userId, @Param("keyword") String keyword,
            @Param("contentIds") List<String> contentIds);

}
