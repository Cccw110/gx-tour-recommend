package com.gx.tour.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 评论 */
@Data
public class CommentVO {

    private Integer id;
    private Integer spotId;
    private String spotName;
    private Integer userId;
    private String username;
    private String nickname;
    private String avatar;
    private String content;
    private Integer rating;
    private Integer status;
    private Integer likeCount;
    /** 当前浏览用户是否已点赞 */
    private Boolean liked;
    private LocalDateTime createdAt;
}
