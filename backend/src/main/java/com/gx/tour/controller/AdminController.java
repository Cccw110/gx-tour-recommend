package com.gx.tour.controller;

import com.gx.tour.common.PageResult;
import com.gx.tour.common.R;
import com.gx.tour.dto.Requests;
import com.gx.tour.entity.User;
import com.gx.tour.service.AdminService;
import com.gx.tour.vo.CommentVO;
import com.gx.tour.vo.RouteVO;
import com.gx.tour.vo.SpotCardVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 后台管理接口（需 ADMIN 角色，由拦截器统一校验）
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    // ---------------- 统计 ----------------

    @GetMapping("/stats/overview")
    public R<Map<String, Object>> overview() {
        Map<String, Object> data = adminService.overview();
        data.put("cityDistribution", adminService.cityDistribution());
        return R.ok(data);
    }

    @GetMapping("/stats/rank")
    public R<List<SpotCardVO>> rank(@RequestParam(defaultValue = "views") String type,
                                    @RequestParam(defaultValue = "10") int limit) {
        return R.ok(adminService.rank(type, limit));
    }

    // ---------------- 景点 ----------------

    @GetMapping("/spots")
    public R<PageResult<SpotCardVO>> spots(@RequestParam(required = false) String kw,
                                           @RequestParam(required = false) Integer status,
                                           @RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "10") int size) {
        return R.ok(adminService.pageSpots(kw, status, page, Math.min(size, 100)));
    }

    @PostMapping("/spots")
    public R<Integer> saveSpot(@Valid @RequestBody Requests.AdminSpotSave req) {
        return R.ok(adminService.saveSpot(req), req.id() == null ? "景点已新增" : "景点已更新");
    }

    @DeleteMapping("/spots/{id}")
    public R<Void> deleteSpot(@PathVariable Integer id) {
        adminService.deleteSpot(id);
        return R.ok(null, "景点已删除");
    }

    @PutMapping("/spots/{id}/status")
    public R<Void> updateSpotStatus(@PathVariable Integer id, @RequestParam Integer status) {
        adminService.updateSpotStatus(id, status);
        return R.ok(null, status == 1 ? "已上架" : "已下架");
    }

    // ---------------- 线路 ----------------

    @GetMapping("/routes")
    public R<List<RouteVO>> routes() {
        return R.ok(adminService.listRoutes());
    }

    @PostMapping("/routes")
    public R<Integer> saveRoute(@Valid @RequestBody Requests.AdminRouteSave req) {
        return R.ok(adminService.saveRoute(req), "线路已创建");
    }

    @DeleteMapping("/routes/{id}")
    public R<Void> deleteRoute(@PathVariable Integer id) {
        adminService.deleteRoute(id);
        return R.ok(null, "线路已删除");
    }

    // ---------------- 用户 ----------------

    @GetMapping("/users")
    public R<PageResult<User>> users(@RequestParam(required = false) String kw,
                                     @RequestParam(defaultValue = "1") int page,
                                     @RequestParam(defaultValue = "10") int size) {
        return R.ok(adminService.pageUsers(kw, page, Math.min(size, 100)));
    }

    @PutMapping("/users/{id}/status")
    public R<Void> updateUserStatus(@PathVariable Integer id, @RequestParam Integer status) {
        adminService.updateUserStatus(id, status);
        return R.ok(null, status == 1 ? "账号已启用" : "账号已禁用");
    }

    // ---------------- 评论 ----------------

    @GetMapping("/comments")
    public R<PageResult<CommentVO>> comments(@RequestParam(required = false) String kw,
                                             @RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "10") int size) {
        return R.ok(adminService.pageComments(kw, page, Math.min(size, 100)));
    }

    @PutMapping("/comments/{id}/status")
    public R<Void> updateCommentStatus(@PathVariable Integer id, @RequestParam Integer status) {
        adminService.updateCommentStatus(id, status);
        return R.ok(null, status == 1 ? "评论已显示" : "评论已隐藏");
    }

    @DeleteMapping("/comments/{id}")
    public R<Void> deleteComment(@PathVariable Integer id) {
        adminService.deleteComment(id);
        return R.ok(null, "评论已删除");
    }
}
