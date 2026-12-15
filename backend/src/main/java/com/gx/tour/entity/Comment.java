package com.gx.tour.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 评论 */
@Data
@TableName("comment")
public class Comment {

    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer userId;
    private Integer spotId;
    private String content;
    /** 1-5 星 */
    private Integer rating;
    /** 1 显示 0 隐藏 */
    private Integer status;
    private LocalDateTime createdAt;
}
