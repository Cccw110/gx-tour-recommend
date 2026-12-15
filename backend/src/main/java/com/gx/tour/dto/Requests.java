package com.gx.tour.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/** 请求体集合（内部类为各接口入参） */
public final class Requests {

    private Requests() {
    }

    public record Login(
            @NotBlank(message = "请输入账号") String username,
            @NotBlank(message = "请输入密码") String password) {
    }

    public record Register(
            @NotBlank(message = "请输入账号") @Size(min = 3, max = 20, message = "账号长度需为3-20位") String username,
            @NotBlank(message = "请输入密码") @Size(min = 6, max = 32, message = "密码长度需为6-32位") String password,
            String nickname) {
    }

    public record RouteItemSave(Integer spotId, Integer dayIndex, Integer sort, String note) {
    }

    public record RouteSave(
            @NotBlank(message = "请填写线路标题") String title,
            Integer days,
            String intro,
            List<RouteItemSave> items) {
    }

    public record CommentSave(
            Integer spotId,
            @NotBlank(message = "请填写评论内容") @Size(max = 500, message = "评论最多500字") String content,
            Integer rating) {
    }

    public record AdminRouteSave(
            @NotEmpty(message = "请选择至少一个景点") List<Integer> spotIds,
            @NotBlank(message = "请填写线路标题") String title,
            Integer days,
            String intro,
            String tags,
            java.math.BigDecimal budget,
            String crowd,
            Integer cityId,
            Integer isOfficial) {
    }

    /** 微信小程序登录：code 换取 openid */
    public record WxLogin(
            @NotBlank(message = "缺少登录凭证 code") String code,
            String nickname,
            String avatar) {
    }

    /** 打卡 */
    public record CheckinSave(String note) {
    }

    /** 门票预约 */
    public record TicketOrderSave(
            @NotNull(message = "请选择景点") Integer spotId,
            @NotNull(message = "请选择游玩日期") LocalDate visitDate,
            Integer quantity,
            @NotBlank(message = "请填写联系人") @Size(max = 32, message = "联系人最多32字") String contactName,
            @NotBlank(message = "请填写手机号") String contactPhone,
            String remark) {
    }

    /** 发布旅行笔记 */
    public record NoteSave(
            @NotBlank(message = "请填写笔记标题") @Size(max = 64, message = "标题最多64字") String title,
            String content,
            Integer spotId,
            String coverUrl,
            List<String> images) {
    }

    /** AI 导游提问：spotId 与 routeId 最多指定其一 */
    public record AiGuideAsk(
            Integer spotId,
            Integer routeId,
            @NotBlank(message = "请输入你的问题") @Size(max = 100, message = "问题最多100字") String question) {
    }

    /** 智能推荐偏好问卷 */
    public record RecommendPreference(
            @Size(max = 3, message = "最多选择 3 个主题标签") List<@Size(max = 32, message = "标签过长") String> tags,
            @Min(value = 1, message = "出行天数至少 1 天") @Max(value = 30, message = "出行天数不能超过 30 天") Integer days,
            @DecimalMin(value = "0", message = "预算不能为负数") java.math.BigDecimal budget,
            @Size(max = 16, message = "人群描述过长") String crowd,
            @Positive(message = "城市编号不正确") Integer cityId) {
    }

    /** 后台景点新增/编辑 */
    public record AdminSpotSave(
            Integer id,
            @NotBlank(message = "请填写景点名称") String name,
            Integer cityId,
            String coverUrl,
            String intro,
            String bestSeason,
            String seasonTags,
            java.math.BigDecimal ticket,
            String openTime,
            String traffic,
            String address,
            String level,
            java.math.BigDecimal lng,
            java.math.BigDecimal lat,
            Integer status,
            List<Integer> tagIds) {
    }
}
