package com.gx.tour.vo;

import lombok.Data;

/** 景点-标签引用（批量查询用） */
@Data
public class TagRefVO {

    private Integer spotId;
    private Integer tagId;
    private String tagName;
}
