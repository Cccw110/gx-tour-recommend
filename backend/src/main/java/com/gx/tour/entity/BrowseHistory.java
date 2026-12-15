package com.gx.tour.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 浏览足迹（每个用户对每个景点保留一条最近浏览记录） */
@Data
@TableName("browse_history")
public class BrowseHistory {

    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer userId;
    private Integer spotId;
    private LocalDateTime viewedAt;
}
