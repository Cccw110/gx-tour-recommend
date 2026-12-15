package com.gx.tour.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 打卡记录（含景点信息） */
@Data
public class CheckinVO {

    private Integer id;
    private Integer spotId;
    private String spotName;
    private String coverUrl;
    private String level;
    private String cityName;
    private String note;
    private LocalDateTime createdAt;
}
