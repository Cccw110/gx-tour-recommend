package com.gx.tour.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 线路中的单个行程点 */
@Data
public class RouteItemVO {

    private Integer id;
    private Integer spotId;
    private String spotName;
    private String spotCover;
    private String spotLevel;
    private String cityName;
    private BigDecimal lng;
    private BigDecimal lat;
    private Integer dayIndex;
    private Integer sort;
    private String note;
}
