package com.gx.tour.controller;

import com.gx.tour.common.PageResult;
import com.gx.tour.common.R;
import com.gx.tour.dto.Requests;
import com.gx.tour.security.UserContext;
import com.gx.tour.service.NoteService;
import com.gx.tour.vo.TravelNoteVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 旅行笔记（游记）接口
 */
@RestController
@RequestMapping("/api/notes")
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    /** 笔记列表：可按景点筛选；mine=true 只看自己的 */
    @GetMapping
    public R<PageResult<TravelNoteVO>> page(@RequestParam(required = false) Integer spotId,
                                            @RequestParam(defaultValue = "false") boolean mine,
                                            @RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "10") int size) {
        Integer viewerId = UserContext.userId();
        return R.ok(noteService.page(viewerId, spotId, mine, page, Math.min(size, 30)));
    }

    /** 笔记详情 */
    @GetMapping("/{id}")
    public R<TravelNoteVO> detail(@PathVariable Integer id) {
        return R.ok(noteService.detail(id, UserContext.userId()));
    }

    /** 发布笔记 */
    @PostMapping
    public R<Integer> create(@Valid @RequestBody Requests.NoteSave req) {
        return R.ok(noteService.create(UserContext.requireUserId(), req), "笔记发布成功");
    }

    /** 删除自己的笔记 */
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Integer id) {
        noteService.delete(UserContext.requireUserId(), id);
        return R.ok(null, "笔记已删除");
    }

    /** 笔记点赞切换 */
    @PostMapping("/{id}/like")
    public R<Map<String, Object>> like(@PathVariable Integer id) {
        boolean liked = noteService.toggleLike(UserContext.requireUserId(), id);
        return R.ok(Map.of("liked", liked), liked ? "已点赞" : "已取消点赞");
    }
}
