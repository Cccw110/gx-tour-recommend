package com.gx.tour.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/** 旅行笔记（游记） */
@Data
public class TravelNoteVO {

    private Integer id;
    private Integer userId;
    private String nickname;
    private String avatar;
    private Integer spotId;
    private String spotName;
    private String title;
    private String content;
    private String coverUrl;
    /** 配图，逗号分隔原始串 */
    private String images;
    private Integer likeCount;
    private Integer views;
    /** 当前浏览用户是否已点赞 */
    private Boolean liked;
    private LocalDateTime createdAt;

    /** 配图列表（供小程序直接使用） */
    public List<String> getImageList() {
        if (images == null || images.isBlank()) {
            return List.of();
        }
        return Arrays.stream(images.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
