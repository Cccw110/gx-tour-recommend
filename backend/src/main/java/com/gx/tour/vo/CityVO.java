package com.gx.tour.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 地市（含景点数量） */
@Data
public class CityVO {

    private Integer id;
    private String name;
    private String code;
    /** 对应前端 SVG 地图 path 的 id */
    private String mapPathKey;
    private BigDecimal lng;
    private BigDecimal lat;
    private String intro;
    /** 上架景点数量 */
    private Integer spotCount;
}
