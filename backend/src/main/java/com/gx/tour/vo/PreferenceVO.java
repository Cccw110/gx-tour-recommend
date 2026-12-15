package com.gx.tour.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 用户旅行偏好 */
@Data
public class PreferenceVO {

    private List<String> tags;
    private Integer days;
    private BigDecimal budget;
    private String crowd;
    private Integer cityId;
    private String cityName;
}
