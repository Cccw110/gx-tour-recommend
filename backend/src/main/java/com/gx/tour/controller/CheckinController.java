package com.gx.tour.controller;

import com.gx.tour.common.R;
import com.gx.tour.dto.Requests;
import com.gx.tour.security.UserContext;
import com.gx.tour.service.CheckinService;
import com.gx.tour.vo.CheckinVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 景点打卡接口（需登录）
 */
@RestController
@RequestMapping("/api/checkins")
public class CheckinController {

    private final CheckinService checkinService;

    public CheckinController(CheckinService checkinService) {
        this.checkinService = checkinService;
    }

    /** 我的打卡足迹 */
    @GetMapping
    public R<List<CheckinVO>> list() {
        return R.ok(checkinService.listByUser(UserContext.requireUserId()));
    }

    /** 打卡（可带随笔） */
    @PostMapping("/{spotId}")
    public R<Map<String, Object>> checkin(@PathVariable Integer spotId,
                                          @RequestBody(required = false) Requests.CheckinSave req) {
        Integer userId = UserContext.requireUserId();
        boolean checkedIn = checkinService.checkin(userId, spotId, req == null ? null : req.note());
        return R.ok(Map.of("checkedIn", checkedIn), "打卡成功");
    }

    /** 取消打卡 */
    @DeleteMapping("/{spotId}")
    public R<Void> cancel(@PathVariable Integer spotId) {
        checkinService.cancel(UserContext.requireUserId(), spotId);
        return R.ok(null, "已取消打卡");
    }
}
