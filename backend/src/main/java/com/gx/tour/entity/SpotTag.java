package com.gx.tour.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** 景点-标签关联 */
@Data
@TableName("spot_tag")
public class SpotTag {

    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer spotId;
    private Integer tagId;
}
