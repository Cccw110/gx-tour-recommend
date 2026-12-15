package com.gx.tour.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** 景点图片 */
@Data
@TableName("spot_image")
public class SpotImage {

    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer spotId;
    private String url;
    private Integer sort;
}
