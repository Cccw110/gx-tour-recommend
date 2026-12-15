package com.gx.tour.vo;

import lombok.Data;

import java.util.List;

/** 线路详情：基本信息 + 按天分组的行程 */
@Data
public class RouteDetailVO {

    private RouteVO route;
    /** 行程点（按天排序） */
    private List<RouteItemVO> items;
    /** 按天分组的行程 */
    private List<DayPlan> dayPlans;

    @Data
    public static class DayPlan {
        private Integer dayIndex;
        private List<RouteItemVO> items;
    }
}
