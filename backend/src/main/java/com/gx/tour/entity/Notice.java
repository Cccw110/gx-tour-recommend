package com.gx.tour.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 景区公告 */
@Data
@TableName("notice")
public class Notice {

    @TableId(type = IdType.AUTO)
    private Integer id;
    private String title;
    private String content;
    /** notice 公告 / activity 活动 / traffic 交通 */
    private String type;
    /** 1 普通 / 2 重要 */
    private Integer level;
    private Integer spotId;
    private Integer cityId;
    private Integer status;
    private LocalDateTime publishAt;
}
