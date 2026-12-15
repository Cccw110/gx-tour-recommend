package com.gx.tour.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 浏览足迹（含景点信息） */
@Data
public class HistoryVO {

    private Integer id;
    private Integer spotId;
    private String spotName;
    private String coverUrl;
    private String level;
    private String cityName;
    private LocalDateTime viewedAt;
}
