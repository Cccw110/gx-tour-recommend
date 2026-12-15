package com.gx.tour.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.gx.tour.common.BusinessException;
import com.gx.tour.dto.Requests;
import com.gx.tour.entity.User;
import com.gx.tour.mapper.UserMapper;
import com.gx.tour.security.JwtUtil;
import com.gx.tour.vo.LoginVO;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 登录注册服务
 */
@Service
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(UserMapper userMapper, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public LoginVO login(Requests.Login req) {
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", req.username().trim()));
        if (user == null || !passwordEncoder.matches(req.password(), user.getPassword())) {
            throw new BusinessException("账号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw BusinessException.forbidden("账号已被禁用，请联系管理员");
        }
        return buildLoginVO(user);
    }

    public LoginVO register(Requests.Register req) {
        String username = req.username().trim();
        if (userMapper.selectCount(new QueryWrapper<User>().eq("username", username)) > 0) {
            throw new BusinessException("该账号已被注册");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setNickname(req.nickname() == null || req.nickname().isBlank() ? username : req.nickname().trim());
        user.setRole("USER");
        user.setStatus(1);
        userMapper.insert(user);
        return buildLoginVO(user);
    }

    public User requireUser(Integer userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.unauthorized("登录状态已失效，请重新登录");
        }
        return user;
    }

    private LoginVO buildLoginVO(User user) {
        LoginVO vo = new LoginVO();
        vo.setToken(jwtUtil.generate(user.getId(), user.getUsername(), user.getRole()));
        vo.setUser(user);
        return vo;
    }
}
