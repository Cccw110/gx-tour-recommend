package com.gx.tour.controller;

import com.gx.tour.common.R;
import com.gx.tour.dto.Requests;
import com.gx.tour.entity.User;
import com.gx.tour.security.UserContext;
import com.gx.tour.service.AuthService;
import com.gx.tour.vo.LoginVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录注册接口
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public R<LoginVO> login(@Valid @RequestBody Requests.Login req) {
        return R.ok(authService.login(req), "登录成功");
    }

    @PostMapping("/register")
    public R<LoginVO> register(@Valid @RequestBody Requests.Register req) {
        return R.ok(authService.register(req), "注册成功");
    }

    /** 获取当前登录用户信息 */
    @GetMapping("/me")
    public R<User> me() {
        Integer userId = UserContext.requireUserId();
        User user = authService.requireUser(userId);
        user.setPassword(null);
        return R.ok(user);
    }
}
