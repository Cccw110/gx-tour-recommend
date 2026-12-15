package com.gx.tour.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** 线路明细 */
@Data
@TableName("route_item")
public class RouteItem {

    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer routeId;
    private Integer spotId;
    /** 第几天 */
    private Integer dayIndex;
    /** 当天顺序 */
    private Integer sort;
    private String note;
}
