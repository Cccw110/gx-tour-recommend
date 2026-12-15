package com.gx.tour.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 景点卡片（列表流） */
@Data
public class SpotCardVO {

    private Integer id;
    private String name;
    private Integer cityId;
    private String cityName;
    private String coverUrl;
    private String level;
    private BigDecimal ticket;
    private String bestSeason;
    private String seasonTags;
    private String intro;
    private BigDecimal lng;
    private BigDecimal lat;
    private Integer views;
    private Integer favoriteCount;
    /** 上架状态：1 上架 / 0 下架（后台管理用） */
    private Integer status;
    private List<String> tags;
    /** 当前登录用户是否已收藏 */
    private Boolean favorited;
    /** 距当前位置距离（km），仅附近景点接口返回 */
    private Double distance;
    /** 推荐匹配度 0-100，仅相似推荐接口返回 */
    private Integer matchScore;
    /** 推荐理由，仅相似推荐接口返回 */
    private String recommendReason;
}
