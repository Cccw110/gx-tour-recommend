package com.gx.tour.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 景点详情 */
@Data
public class SpotDetailVO {

    private Integer id;
    private String name;
    private Integer cityId;
    private String cityName;
    private String coverUrl;
    private String intro;
    private String bestSeason;
    private String seasonTags;
    private BigDecimal ticket;
    private String openTime;
    private String traffic;
    private String address;
    private String level;
    private BigDecimal lng;
    private BigDecimal lat;
    private Integer views;
    private Integer favoriteCount;
    private List<String> images;
    private List<String> tags;
    /** 当前登录用户是否已收藏 */
    private Boolean favorited;
    /** 当前登录用户是否已打卡 */
    private Boolean checkedIn;
    /** 打卡人数 */
    private Integer checkinCount;
    /** 同城其他推荐 */
    private List<SpotCardVO> nearby;
    private List<CommentVO> comments;
}
