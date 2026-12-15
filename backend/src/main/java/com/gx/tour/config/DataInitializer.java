package com.gx.tour.config;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.gx.tour.entity.User;
import com.gx.tour.mapper.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 首次启动初始化账号：
 *  - 管理员 admin / 123456
 *  - 演示用户 demo / 123456
 * 密码使用 BCrypt 加密，避免在 SQL 脚本中硬编码密文。
 */
@Slf4j
@Configuration
public class DataInitializer {

    @Bean
    public ApplicationRunner initAccounts(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        return args -> {
            createIfAbsent(userMapper, passwordEncoder, "admin", "123456", "系统管理员", "ADMIN", 0);
            createIfAbsent(userMapper, passwordEncoder, "demo", "123456", "旅行体验官", "USER", 120);
        };
    }

    private void createIfAbsent(UserMapper userMapper, PasswordEncoder encoder,
                                String username, String rawPassword, String nickname, String role, int points) {
        Long count = userMapper.selectCount(new QueryWrapper<User>().eq("username", username));
        if (count != null && count > 0) {
            return;
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(encoder.encode(rawPassword));
        user.setNickname(nickname);
        user.setRole(role);
        user.setStatus(1);
        user.setPoints(points);
        userMapper.insert(user);
        log.info("已初始化账号: {} / {} ({})", username, rawPassword, role);
    }
}
