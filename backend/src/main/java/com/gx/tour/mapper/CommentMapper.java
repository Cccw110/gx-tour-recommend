package com.gx.tour.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gx.tour.entity.Comment;
import com.gx.tour.vo.CommentVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CommentMapper extends BaseMapper<Comment> {

    /** 某景点的可见评论（含点赞数与当前用户点赞状态） */
    @Select("""
            SELECT cm.id, cm.spot_id AS spotId, cm.user_id AS userId, cm.content, cm.rating, cm.status, cm.created_at AS createdAt,
                   COALESCE(u.nickname, u.username, '游客') AS nickname, u.avatar,
                   (SELECT COUNT(*) FROM comment_like cl WHERE cl.comment_id = cm.id) AS likeCount,
                   EXISTS(SELECT 1 FROM comment_like cl2 WHERE cl2.comment_id = cm.id AND cl2.user_id = #{userId}) AS liked
            FROM comment cm
            LEFT JOIN user u ON u.id = cm.user_id
            WHERE cm.spot_id = #{spotId} AND cm.status = 1
            ORDER BY cm.created_at DESC
            LIMIT 30
            """)
    List<CommentVO> selectBySpotId(@Param("spotId") Integer spotId, @Param("userId") Integer userId);
}
