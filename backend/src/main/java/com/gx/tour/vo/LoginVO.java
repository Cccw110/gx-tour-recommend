package com.gx.tour.vo;

import com.gx.tour.entity.User;
import lombok.Data;

/** 登录返回：token + 用户信息 */
@Data
public class LoginVO {

    private String token;
    private User user;
}
