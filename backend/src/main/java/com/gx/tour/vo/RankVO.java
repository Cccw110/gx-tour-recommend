package com.gx.tour.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 榜单条目 */
@Data
public class RankVO {

    private Integer rank;
    private Integer spotId;
    private String name;
    private String coverUrl;
    private String cityName;
    private String level;
    private BigDecimal ticket;
    private Integer views;
    private Integer favoriteCount;
    private Long checkinCount;
    private Double rating;
    private Long commentCount;
    /** 当前榜单主指标值 */
    private Double metricValue;
}
