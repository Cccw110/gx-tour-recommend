package com.gx.tour.controller;

import com.gx.tour.common.R;
import com.gx.tour.dto.Requests;
import com.gx.tour.security.UserContext;
import com.gx.tour.service.RecommendService;
import com.gx.tour.vo.PreferenceVO;
import com.gx.tour.vo.RouteVO;
import com.gx.tour.vo.SpotCardVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * 智能推荐接口：线路推荐、相似景点、偏好问卷
 */
@RestController
@RequestMapping("/api/recommend")
public class RecommendController {

    private final RecommendService recommendService;

    public RecommendController(RecommendService recommendService) {
        this.recommendService = recommendService;
    }

    /** 线路推荐：未登录也可按问卷条件推荐；登录后自动叠加已保存偏好 */
    @GetMapping("/routes")
    public R<List<RouteVO>> routes(@RequestParam(required = false) String tags,
                                  @RequestParam(required = false) Integer days,
                                  @RequestParam(required = false) BigDecimal budget,
                                  @RequestParam(required = false) String crowd,
                                  @RequestParam(required = false) Integer cityId) {
        return R.ok(recommendService.recommendRoutes(UserContext.userId(), tags, days, budget, crowd, cityId));
    }

    /** 相似景点推荐 */
    @GetMapping("/similar/{spotId}")
    public R<List<SpotCardVO>> similar(@PathVariable Integer spotId,
                                       @RequestParam(defaultValue = "6") Integer limit) {
        return R.ok(recommendService.similarSpots(spotId, limit == null ? 6 : limit));
    }

    /** 获取已保存的偏好 */
    @GetMapping("/preference")
    public R<PreferenceVO> preference() {
        return R.ok(recommendService.preference(UserContext.requireUserId()));
    }

    /** 保存偏好问卷 */
    @PostMapping("/preference")
    public R<PreferenceVO> savePreference(@Valid @RequestBody Requests.RecommendPreference req) {
        return R.ok(recommendService.savePreference(UserContext.requireUserId(), req), "偏好已保存");
    }
}
