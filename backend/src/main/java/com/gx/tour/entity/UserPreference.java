package com.gx.tour.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 用户旅行偏好（用于线路智能推荐） */
@Data
@TableName("user_preference")
public class UserPreference {

    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer userId;
    /** 偏好标签，逗号分隔 */
    private String tags;
    /** 期望天数 */
    private Integer days;
    /** 人均预算（元） */
    private BigDecimal budget;
    /** 出行人群 */
    private String crowd;
    /** 意向城市 */
    private Integer cityId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
