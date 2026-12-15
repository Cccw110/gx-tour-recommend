package com.gx.tour.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 旅行笔记（游记） */
@Data
@TableName("travel_note")
public class TravelNote {

    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer userId;
    /** 关联景点，可为空 */
    private Integer spotId;
    private String title;
    private String content;
    private String coverUrl;
    /** 配图，逗号分隔 */
    private String images;
    private Integer likeCount;
    private Integer views;
    /** 1 显示 0 隐藏 */
    private Integer status;
    private LocalDateTime createdAt;
}
