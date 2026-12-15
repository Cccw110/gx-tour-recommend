package com.gx.tour.controller;

import com.gx.tour.common.R;
import com.gx.tour.dto.Requests;
import com.gx.tour.security.UserContext;
import com.gx.tour.service.CommentService;
import com.gx.tour.vo.CommentVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 评论接口
 */
@RestController
@RequestMapping("/api/comments")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping
    public R<List<CommentVO>> list(@RequestParam Integer spotId) {
        return R.ok(commentService.listBySpot(spotId, UserContext.userId()));
    }

    @PostMapping
    public R<Void> add(@Valid @RequestBody Requests.CommentSave req) {
        commentService.add(UserContext.requireUserId(), req);
        return R.ok(null, "评论发布成功");
    }

    /** 评论点赞切换 */
    @PostMapping("/{id}/like")
    public R<Map<String, Object>> like(@PathVariable Integer id) {
        boolean liked = commentService.toggleLike(UserContext.requireUserId(), id);
        return R.ok(Map.of("liked", liked), liked ? "已点赞" : "已取消点赞");
    }
}
