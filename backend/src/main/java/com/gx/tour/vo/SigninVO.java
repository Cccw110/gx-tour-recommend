package com.gx.tour.vo;

import lombok.Data;

import java.util.List;

/** 签到状态与积分概览 */
@Data
public class SigninVO {

    /** 今日是否已签到 */
    private Boolean signedToday;
    /** 连续签到天数 */
    private Integer continuousDays;
    /** 当前总积分 */
    private Integer totalPoints;
    /** 本月已签到天数 */
    private Integer monthDays;
    /** 本月已签到日期（yyyy-MM-dd） */
    private List<String> days;
}
