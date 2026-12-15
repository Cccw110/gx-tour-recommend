package com.gx.tour.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gx.tour.common.BusinessException;
import com.gx.tour.dto.Requests;
import com.gx.tour.entity.User;
import com.gx.tour.mapper.UserMapper;
import com.gx.tour.security.JwtUtil;
import com.gx.tour.vo.LoginVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

/**
 * 微信小程序登录服务：
 *  - 配置了 AppID/AppSecret 时，code 通过 jscode2session 换取真实 openid
 *  - 未配置时降级为本地模拟 openid（mock_{code}），便于开发调试
 */
@Service
public class WxService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${gx.wx.appid:}")
    private String appid;

    @Value("${gx.wx.secret:}")
    private String secret;

    public WxService(UserMapper userMapper, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public LoginVO login(Requests.WxLogin req) {
        String openid = resolveOpenid(req.code());
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("openid", openid).last("LIMIT 1"));
        if (user == null) {
            user = registerByOpenid(openid, req);
        } else {
            boolean changed = false;
            if (req.nickname() != null && !req.nickname().isBlank() && !req.nickname().trim().equals(user.getNickname())) {
                user.setNickname(req.nickname().trim());
                changed = true;
            }
            if (req.avatar() != null && !req.avatar().isBlank() && !req.avatar().equals(user.getAvatar())) {
                user.setAvatar(req.avatar());
                changed = true;
            }
            if (changed) {
                userMapper.updateById(user);
            }
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw BusinessException.forbidden("账号已被禁用，请联系管理员");
        }
        user.setPassword(null);

        LoginVO vo = new LoginVO();
        vo.setToken(jwtUtil.generate(user.getId(), user.getUsername(), user.getRole()));
        vo.setUser(user);
        return vo;
    }

    /** 首次微信登录：自动创建用户 */
    private User registerByOpenid(String openid, Requests.WxLogin req) {
        String suffix = shortId(openid);
        String username = "wx_" + suffix;
        if (userMapper.selectCount(new QueryWrapper<User>().eq("username", username)) > 0) {
            username = "wx_" + suffix + "_" + UUID.randomUUID().toString().substring(0, 4);
        }
        User user = new User();
        user.setOpenid(openid);
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setNickname(req.nickname() == null || req.nickname().isBlank()
                ? "微信用户" + suffix.substring(Math.max(0, suffix.length() - 6))
                : req.nickname().trim());
        user.setAvatar(req.avatar());
        user.setRole("USER");
        user.setStatus(1);
        userMapper.insert(user);
        return user;
    }

    private String resolveOpenid(String code) {
        boolean configured = appid != null && !appid.isBlank() && secret != null && !secret.isBlank();
        if (!configured) {
            return "mock_" + code;
        }
        try {
            String url = "https://api.weixin.qq.com/sns/jscode2session?appid=" + appid
                    + "&secret=" + secret
                    + "&js_code=" + URLEncoder.encode(code, StandardCharsets.UTF_8)
                    + "&grant_type=authorization_code";
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(8)).GET().build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode node = objectMapper.readTree(response.body());
            if (node.hasNonNull("openid")) {
                return node.get("openid").asText();
            }
            String errmsg = node.hasNonNull("errmsg") ? node.get("errmsg").asText() : "未知错误";
            throw new BusinessException("微信登录失败：" + errmsg);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("微信登录失败，请稍后重试");
        }
    }

    private String shortId(String openid) {
        String raw = openid.replaceAll("[^0-9a-zA-Z]", "");
        if (raw.isEmpty()) {
            raw = UUID.randomUUID().toString().replace("-", "");
        }
        return raw.length() <= 16 ? raw : raw.substring(raw.length() - 16);
    }
}
