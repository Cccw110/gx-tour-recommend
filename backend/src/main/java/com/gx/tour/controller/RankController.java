package com.gx.tour.controller;

import com.gx.tour.common.R;
import com.gx.tour.service.RankService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 榜单中心接口（游客可读）
 */
@RestController
@RequestMapping("/api/ranks")
public class RankController {

    private final RankService rankService;

    public RankController(RankService rankService) {
        this.rankService = rankService;
    }

    /** 榜单：hot / favorite / checkin / rating */
    @GetMapping
    public R<Map<String, Object>> rank(@RequestParam(defaultValue = "hot") String type,
                                       @RequestParam(defaultValue = "20") int limit) {
        return R.ok(rankService.rank(type, limit));
    }
}
