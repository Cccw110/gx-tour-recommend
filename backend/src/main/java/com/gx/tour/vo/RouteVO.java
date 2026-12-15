package com.gx.tour.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 线路（列表） */
@Data
public class RouteVO {

    private Integer id;
    private String title;
    private Integer days;
    private String coverUrl;
    private String intro;
    private Integer isOfficial;
    private Integer views;
    private LocalDateTime createdAt;
    /** 创建者昵称，官方线路为「官方推荐」 */
    private String authorName;
    /** 途经景点数量 */
    private Integer spotCount;
    /** 途经城市名称（去重，最多3个） */
    private List<String> cityNames;

    /** 线路标签 */
    private List<String> tags;
    /** 人均预算（元） */
    private BigDecimal budget;
    /** 适合人群 */
    private List<String> crowd;
    /** 主要目的地城市 */
    private Integer cityId;
    /** 主要目的地城市名称 */
    private String cityName;
    /** 推荐匹配度 0-100，仅智能推荐接口返回 */
    private Integer matchScore;
    /** 推荐理由，仅智能推荐接口返回 */
    private String recommendReason;
}
