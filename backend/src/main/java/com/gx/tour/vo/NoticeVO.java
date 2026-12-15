package com.gx.tour.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 景区公告 */
@Data
public class NoticeVO {

    private Integer id;
    private String title;
    private String content;
    private String type;
    /** 类型中文：公告 / 活动 / 交通 */
    private String typeText;
    private Integer level;
    private Integer spotId;
    private String spotName;
    private Integer cityId;
    private String cityName;
    private LocalDateTime publishAt;
}
