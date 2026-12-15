package com.gx.tour.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 景点打卡记录 */
@Data
@TableName("checkin")
public class Checkin {

    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer userId;
    private Integer spotId;
    /** 打卡随笔 */
    private String note;
    private LocalDateTime createdAt;
}
