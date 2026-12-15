package com.gx.tour.controller;

import com.gx.tour.common.PageResult;
import com.gx.tour.common.R;
import com.gx.tour.service.NoticeService;
import com.gx.tour.vo.NoticeVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 景区公告接口（游客可读）
 */
@RestController
@RequestMapping("/api/notices")
public class NoticeController {

    private final NoticeService noticeService;

    public NoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    /** 公告分页 */
    @GetMapping
    public R<PageResult<NoticeVO>> page(@RequestParam(required = false) String type,
                                        @RequestParam(required = false) Integer cityId,
                                        @RequestParam(required = false) Integer spotId,
                                        @RequestParam(defaultValue = "1") int page,
                                        @RequestParam(defaultValue = "10") int size) {
        return R.ok(noticeService.page(type, cityId, spotId, page, Math.min(size, 50)));
    }

    /** 最新公告（首页公告条） */
    @GetMapping("/latest")
    public R<List<NoticeVO>> latest(@RequestParam(defaultValue = "3") int limit) {
        return R.ok(noticeService.latest(limit));
    }

    /** 公告详情 */
    @GetMapping("/{id}")
    public R<NoticeVO> detail(@PathVariable Integer id) {
        return R.ok(noticeService.detail(id));
    }
}
