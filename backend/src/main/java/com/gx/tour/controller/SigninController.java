package com.gx.tour.controller;

import com.gx.tour.common.R;
import com.gx.tour.security.UserContext;
import com.gx.tour.service.SigninService;
import com.gx.tour.vo.SigninVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 每日签到与积分接口（需登录）
 */
@RestController
@RequestMapping("/api/signins")
public class SigninController {

    private final SigninService signinService;

    public SigninController(SigninService signinService) {
        this.signinService = signinService;
    }

    /** 签到状态与积分概览 */
    @GetMapping("/status")
    public R<SigninVO> status() {
        return R.ok(signinService.status(UserContext.requireUserId()));
    }

    /** 今日签到 */
    @PostMapping
    public R<Map<String, Object>> sign() {
        return R.ok(signinService.sign(UserContext.requireUserId()), "签到成功");
    }
}
