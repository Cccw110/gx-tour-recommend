package com.gx.tour.controller;

import com.gx.tour.common.R;
import com.gx.tour.dto.Requests;
import com.gx.tour.service.WxService;
import com.gx.tour.vo.LoginVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 微信小程序登录接口
 */
@RestController
@RequestMapping("/api/wx")
public class WxController {

    private final WxService wxService;

    public WxController(WxService wxService) {
        this.wxService = wxService;
    }

    /** wx.login 获取的 code 换取登录态 token */
    @PostMapping("/login")
    public R<LoginVO> login(@Valid @RequestBody Requests.WxLogin req) {
        return R.ok(wxService.login(req), "登录成功");
    }
}
