package com.gx.tour.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gx.tour.entity.TravelNote;
import com.gx.tour.vo.TravelNoteVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface TravelNoteMapper extends BaseMapper<TravelNote> {

    /** 笔记分页（含作者与景点信息、当前浏览用户是否点赞） */
    @Select("""
            <script>
            SELECT n.id, n.user_id AS userId, n.spot_id AS spotId, n.title, n.content,
                   n.cover_url AS coverUrl, n.images, n.like_count AS likeCount, n.views,
                   n.created_at AS createdAt,
                   COALESCE(u.nickname, u.username, '旅行者') AS nickname, u.avatar,
                   s.name AS spotName,
                   EXISTS(SELECT 1 FROM note_like nl WHERE nl.note_id = n.id AND nl.user_id = #{viewerId}) AS liked
            FROM travel_note n
            LEFT JOIN user u ON u.id = n.user_id
            LEFT JOIN scenic_spot s ON s.id = n.spot_id
            WHERE n.status = 1
            <if test="authorId != null"> AND n.user_id = #{authorId} </if>
            <if test="spotId != null"> AND n.spot_id = #{spotId} </if>
            ORDER BY n.created_at DESC
            </script>
            """)
    IPage<TravelNoteVO> selectNotePage(Page<TravelNoteVO> page,
                                       @Param("viewerId") Integer viewerId,
                                       @Param("authorId") Integer authorId,
                                       @Param("spotId") Integer spotId);

    /** 单条笔记详情 */
    @Select("""
            SELECT n.id, n.user_id AS userId, n.spot_id AS spotId, n.title, n.content,
                   n.cover_url AS coverUrl, n.images, n.like_count AS likeCount, n.views,
                   n.created_at AS createdAt,
                   COALESCE(u.nickname, u.username, '旅行者') AS nickname, u.avatar,
                   s.name AS spotName,
                   EXISTS(SELECT 1 FROM note_like nl WHERE nl.note_id = n.id AND nl.user_id = #{viewerId}) AS liked
            FROM travel_note n
            LEFT JOIN user u ON u.id = n.user_id
            LEFT JOIN scenic_spot s ON s.id = n.spot_id
            WHERE n.id = #{id}
            """)
    TravelNoteVO selectNoteDetail(@Param("id") Integer id, @Param("viewerId") Integer viewerId);
}
