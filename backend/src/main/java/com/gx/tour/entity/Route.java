package com.gx.tour.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 线路 */
@Data
@TableName("route")
public class Route {

    @TableId(type = IdType.AUTO)
    private Integer id;
    /** 创建者，官方线路为空 */
    private Integer userId;
    private String title;
    private Integer days;
    private String coverUrl;
    private String intro;
    /** 线路标签，逗号分隔 */
    private String tags;
    /** 人均预算（元） */
    private BigDecimal budget;
    /** 适合人群，逗号分隔 */
    private String crowd;
    /** 主要目的地城市 */
    private Integer cityId;
    /** 1 官方推荐 0 用户自建 */
    private Integer isOfficial;
    private Integer views;
    private LocalDateTime createdAt;
}
