package com.gx.tour.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.gx.tour.common.BusinessException;
import com.gx.tour.dto.Requests;
import com.gx.tour.entity.Comment;
import com.gx.tour.entity.CommentLike;
import com.gx.tour.mapper.CommentLikeMapper;
import com.gx.tour.mapper.CommentMapper;
import com.gx.tour.vo.CommentVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 评论服务
 */
@Service
public class CommentService {

    private final CommentMapper commentMapper;
    private final CommentLikeMapper commentLikeMapper;

    public CommentService(CommentMapper commentMapper, CommentLikeMapper commentLikeMapper) {
        this.commentMapper = commentMapper;
        this.commentLikeMapper = commentLikeMapper;
    }

    public List<CommentVO> listBySpot(Integer spotId, Integer userId) {
        return commentMapper.selectBySpotId(spotId, userId);
    }

    public void add(Integer userId, Requests.CommentSave req) {
        Comment comment = new Comment();
        comment.setUserId(userId);
        comment.setSpotId(req.spotId());
        comment.setContent(req.content().trim());
        comment.setRating(req.rating() == null ? 5 : Math.min(Math.max(req.rating(), 1), 5));
        comment.setStatus(1);
        commentMapper.insert(comment);
    }

    /** 切换评论点赞，返回切换后是否已点赞 */
    @Transactional
    public boolean toggleLike(Integer userId, Integer commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null || comment.getStatus() == null || comment.getStatus() != 1) {
            throw BusinessException.notFound("评论不存在或已隐藏");
        }
        QueryWrapper<CommentLike> wrapper = new QueryWrapper<CommentLike>()
                .eq("user_id", userId).eq("comment_id", commentId);
        CommentLike exists = commentLikeMapper.selectOne(wrapper.last("LIMIT 1"));
        if (exists != null) {
            commentLikeMapper.deleteById(exists.getId());
            return false;
        }
        CommentLike like = new CommentLike();
        like.setUserId(userId);
        like.setCommentId(commentId);
        commentLikeMapper.insert(like);
        return true;
    }
}
