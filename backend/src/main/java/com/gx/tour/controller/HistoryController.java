package com.gx.tour.controller;

import com.gx.tour.common.R;
import com.gx.tour.security.UserContext;
import com.gx.tour.service.HistoryService;
import com.gx.tour.vo.HistoryVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 浏览足迹接口（需登录）
 */
@RestController
@RequestMapping("/api/histories")
public class HistoryController {

    private final HistoryService historyService;

    public HistoryController(HistoryService historyService) {
        this.historyService = historyService;
    }

    /** 我的浏览足迹 */
    @GetMapping
    public R<List<HistoryVO>> list() {
        return R.ok(historyService.listByUser(UserContext.requireUserId()));
    }

    /** 记录一次浏览 */
    @PostMapping("/{spotId}")
    public R<Void> record(@PathVariable Integer spotId) {
        historyService.record(UserContext.requireUserId(), spotId);
        return R.ok();
    }

    /** 清空足迹 */
    @DeleteMapping
    public R<Void> clear() {
        historyService.clear(UserContext.requireUserId());
        return R.ok(null, "足迹已清空");
    }

    /** 删除单条足迹 */
    @DeleteMapping("/{spotId}")
    public R<Void> remove(@PathVariable Integer spotId) {
        historyService.remove(UserContext.requireUserId(), spotId);
        return R.ok(null, "已删除");
    }
}
