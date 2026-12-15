package com.gx.tour.controller;

import com.gx.tour.common.R;
import com.gx.tour.security.UserContext;
import com.gx.tour.service.FavoriteService;
import com.gx.tour.vo.SpotCardVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 收藏接口（需登录）
 */
@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    /** 我的收藏 */
    @GetMapping
    public R<List<SpotCardVO>> list() {
        return R.ok(favoriteService.listByUser(UserContext.requireUserId()));
    }

    /** 切换收藏状态 */
    @PostMapping("/{spotId}")
    public R<Map<String, Object>> toggle(@PathVariable Integer spotId) {
        boolean favorited = favoriteService.toggle(UserContext.requireUserId(), spotId);
        return R.ok(Map.of("favorited", favorited), favorited ? "已加入收藏" : "已取消收藏");
    }

    @DeleteMapping("/{spotId}")
    public R<Void> remove(@PathVariable Integer spotId) {
        favoriteService.remove(UserContext.requireUserId(), spotId);
        return R.ok(null, "已取消收藏");
    }
}
