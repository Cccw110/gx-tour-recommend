package com.gx.tour.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

/** 用户 */
@Data
@TableName("user")
public class User {

    @TableId(type = IdType.AUTO)
    private Integer id;
    private String username;
    /** BCrypt 密码，不序列化返回 */
    @JsonIgnore
    private String password;
    private String nickname;
    private String avatar;
    private String phone;
    /** 微信小程序 openid */
    private String openid;
    /** 性别 1男 2女 0未知 */
    private Integer gender;
    /** 积分 */
    private Integer points;
    /** USER / ADMIN */
    private String role;
    private Integer status;
    private LocalDateTime createdAt;
}
