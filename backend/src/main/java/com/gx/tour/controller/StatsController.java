package com.gx.tour.controller;

import com.gx.tour.common.R;
import com.gx.tour.service.AdminService;
import com.gx.tour.service.SpotService;
import com.gx.tour.vo.SpotCardVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 数据统计接口（首页热门榜与概览，游客可访问）
 */
@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final SpotService spotService;
    private final AdminService adminService;

    public StatsController(SpotService spotService, AdminService adminService) {
        this.spotService = spotService;
        this.adminService = adminService;
    }

    @GetMapping("/hot")
    public R<List<SpotCardVO>> hot(@RequestParam(defaultValue = "views") String type,
                                   @RequestParam(defaultValue = "6") int limit) {
        return R.ok(spotService.hot(type, limit));
    }

    /** 首页概览数字 + 地市分布 */
    @GetMapping("/overview")
    public R<Map<String, Object>> overview() {
        Map<String, Object> data = adminService.overview();
        data.put("cityDistribution", adminService.cityDistribution());
        return R.ok(data);
    }
}
