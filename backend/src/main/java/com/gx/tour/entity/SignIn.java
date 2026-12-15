package com.gx.tour.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 每日签到记录 */
@Data
@TableName("sign_in")
public class SignIn {

    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer userId;
    private LocalDate signDate;
    private Integer points;
    private LocalDateTime createdAt;
}
