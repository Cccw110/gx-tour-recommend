package com.gx.tour.controller;

import com.gx.tour.common.R;
import com.gx.tour.dto.Requests;
import com.gx.tour.security.UserContext;
import com.gx.tour.service.RouteService;
import com.gx.tour.vo.RouteDetailVO;
import com.gx.tour.vo.RouteVO;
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

/**
 * 线路（攻略）接口
 */
@RestController
@RequestMapping("/api/routes")
public class RouteController {

    private final RouteService routeService;

    public RouteController(RouteService routeService) {
        this.routeService = routeService;
    }

    /** 线路列表：official=true 返回官方推荐 */
    @GetMapping
    public R<List<RouteVO>> list(@RequestParam(defaultValue = "true") boolean official) {
        return R.ok(official ? routeService.official() : routeService.mine(UserContext.requireUserId()));
    }

    /** 我的线路 */
    @GetMapping("/mine")
    public R<List<RouteVO>> mine() {
        return R.ok(routeService.mine(UserContext.requireUserId()));
    }

    /** 线路详情 */
    @GetMapping("/{id}")
    public R<RouteDetailVO> detail(@PathVariable Integer id) {
        return R.ok(routeService.detail(id));
    }

    /** 新建线路 */
    @PostMapping
    public R<Integer> save(@Valid @RequestBody Requests.RouteSave req) {
        return R.ok(routeService.save(UserContext.requireUserId(), req), "线路已保存");
    }

    /** 更新线路 */
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Integer id, @Valid @RequestBody Requests.RouteSave req) {
        routeService.update(UserContext.requireUserId(), id, req);
        return R.ok(null, "线路已更新");
    }

    /** 删除线路 */
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Integer id) {
        routeService.delete(UserContext.requireUserId(), id);
        return R.ok(null, "线路已删除");
    }
}
