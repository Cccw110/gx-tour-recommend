package com.gx.tour.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 景点 */
@Data
@TableName("scenic_spot")
public class ScenicSpot {

    @TableId(type = IdType.AUTO)
    private Integer id;
    private String name;
    private Integer cityId;
    private String coverUrl;
    private String intro;
    /** 最佳季节展示文案 */
    private String bestSeason;
    /** 归一化季节标签（春,夏,秋,冬） */
    private String seasonTags;
    private BigDecimal ticket;
    private String openTime;
    private String traffic;
    private String address;
    private String level;
    private BigDecimal lng;
    private BigDecimal lat;
    /** 1 上架 0 下架 */
    private Integer status;
    private Integer views;
    private Integer favoriteCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
