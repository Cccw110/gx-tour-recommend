package com.gx.tour.controller;

import com.gx.tour.common.PageResult;
import com.gx.tour.common.R;
import com.gx.tour.service.SpotService;
import com.gx.tour.vo.SpotCardVO;
import com.gx.tour.vo.SpotDetailVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 景点接口（游客可访问）
 */
@RestController
@RequestMapping("/api/spots")
public class SpotController {

    private final SpotService spotService;

    public SpotController(SpotService spotService) {
        this.spotService = spotService;
    }

    /** 景点分页查询：支持城市 / 标签 / 季节 / 关键词 / 排序 */
    @GetMapping
    public R<PageResult<SpotCardVO>> page(@RequestParam(required = false) Integer cityId,
                                          @RequestParam(required = false) String cityKey,
                                          @RequestParam(required = false) Integer tagId,
                                          @RequestParam(required = false) String season,
                                          @RequestParam(required = false) String kw,
                                          @RequestParam(defaultValue = "hot") String sort,
                                          @RequestParam(defaultValue = "1") int page,
                                          @RequestParam(defaultValue = "12") int size) {
        return R.ok(spotService.page(cityId, cityKey, tagId, season, kw, sort, page, Math.min(size, 60)));
    }

    /** 季节筛选项 */
    @GetMapping("/seasons")
    public R<List<Map<String, Object>>> seasons() {
        return R.ok(spotService.seasonOptions());
    }

    /** 热门排行 */
    @GetMapping("/hot")
    public R<List<SpotCardVO>> hot(@RequestParam(defaultValue = "views") String type,
                                   @RequestParam(defaultValue = "8") int limit) {
        return R.ok(spotService.hot(type, limit));
    }

    /** 附近景点：按经纬度由近到远 */
    @GetMapping("/nearby")
    public R<List<SpotCardVO>> nearby(@RequestParam double lng,
                                      @RequestParam double lat,
                                      @RequestParam(defaultValue = "100") double radius,
                                      @RequestParam(defaultValue = "20") int limit) {
        return R.ok(spotService.nearby(lng, lat, radius, limit));
    }

    /** 景点详情 */
    @GetMapping("/{id}")
    public R<SpotDetailVO> detail(@PathVariable Integer id) {
        return R.ok(spotService.detail(id));
    }
}
