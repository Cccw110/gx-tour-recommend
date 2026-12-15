package com.gx.tour.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/** 地市 */
@Data
@TableName("city")
public class City {

    @TableId(type = IdType.AUTO)
    private Integer id;
    private String name;
    private String code;
    /** 对应前端 SVG path 的 id */
    private String mapPathKey;
    private BigDecimal lng;
    private BigDecimal lat;
    private String intro;
    private Integer sort;
}
