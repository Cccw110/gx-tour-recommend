package com.gx.tour.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.gx.tour.entity.Notice;
import com.gx.tour.entity.Route;
import com.gx.tour.entity.ScenicSpot;
import com.gx.tour.mapper.NoticeMapper;
import com.gx.tour.mapper.RouteItemMapper;
import com.gx.tour.mapper.RouteMapper;
import com.gx.tour.mapper.ScenicSpotMapper;
import com.gx.tour.vo.AiGuideVO;
import com.gx.tour.vo.RouteItemVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 模拟 AI 导游：按关键词识别意图，结合景点、公告、同城推荐等真实数据组织回答。
 * 不依赖外部大模型接口，答辩演示稳定、零成本。
 */
@Service
public class AiGuideService {

    private static final List<String> SPOT_SUGGESTIONS =
            List.of("门票多少钱？", "开放时间是几点？", "怎么去？", "最佳游玩季节？");

    private static final List<String> GENERAL_SUGGESTIONS =
            List.of("怎么预约门票？", "推荐几个热门景点", "签到怎么攒积分？", "附近有什么景点？");

    private static final List<String> ROUTE_SUGGESTIONS =
            List.of("这条线路怎么安排？", "大概要花多少钱？", "什么季节去最好？", "适合带小孩吗？");

    private final ScenicSpotMapper spotMapper;
    private final NoticeMapper noticeMapper;
    private final RouteMapper routeMapper;
    private final RouteItemMapper routeItemMapper;
    private final SpotAssembler assembler;

    public AiGuideService(ScenicSpotMapper spotMapper, NoticeMapper noticeMapper,
                          RouteMapper routeMapper, RouteItemMapper routeItemMapper,
                          SpotAssembler assembler) {
        this.spotMapper = spotMapper;
        this.noticeMapper = noticeMapper;
        this.routeMapper = routeMapper;
        this.routeItemMapper = routeItemMapper;
        this.assembler = assembler;
    }

    /** 回答导游提问；spotId、routeId 可为空，表示通用咨询 */
    public AiGuideVO answer(Integer spotId, Integer routeId, String question) {
        String q = normalize(question);
        String intent = detectIntent(q);
        AiGuideVO vo = new AiGuideVO();
        vo.setIntent(intent);

        RouteContext ctx = loadRoute(routeId);
        if (ctx != null) {
            vo.setSpotName(ctx.route.getTitle());
            vo.setAnswer(replyForRoute(intent, ctx, q));
            vo.setSuggestions(ROUTE_SUGGESTIONS);
            return vo;
        }

        ScenicSpot spot = null;
        if (spotId != null) {
            ScenicSpot found = spotMapper.selectById(spotId);
            if (found != null && found.getStatus() != null && found.getStatus() == 1) {
                spot = found;
            }
        }
        vo.setSpotName(spot != null ? spot.getName() : "广西");
        vo.setAnswer(reply(intent, spot, q));
        vo.setSuggestions(spot != null ? SPOT_SUGGESTIONS : GENERAL_SUGGESTIONS);
        return vo;
    }

    private RouteContext loadRoute(Integer routeId) {
        if (routeId == null) {
            return null;
        }
        Route route = routeMapper.selectById(routeId);
        if (route == null) {
            return null;
        }
        List<RouteItemVO> items = routeItemMapper.selectDetailByRouteId(routeId);
        List<Integer> spotIds = items.stream().map(RouteItemVO::getSpotId).distinct().toList();
        List<ScenicSpot> spots = spotIds.isEmpty() ? List.of()
                : spotMapper.selectList(new QueryWrapper<ScenicSpot>().in("id", spotIds));
        return new RouteContext(route, items, spots);
    }

    /** 线路视角的导游回答 */
    private String replyForRoute(String intent, RouteContext ctx, String q) {
        Route route = ctx.route;
        ScenicSpot first = ctx.spots.isEmpty() ? null : ctx.spots.get(0);
        switch (intent) {
            case "greeting":
                return "你好，我是「" + route.getTitle() + "」的 AI 导游，可以给你讲这条线路的行程安排、预算、季节和适合人群，想问点什么？";
            case "route":
            case "duration":
                return itineraryReply(ctx);
            case "ticket":
                return routeCostReply(ctx);
            case "season":
                return routeSeasonReply(ctx);
            case "time":
                return routeOpenTimeReply(ctx);
            case "notice":
                return routeNoticeReply(ctx);
            case "crowd":
                return routeCrowdReply(ctx, q);
            case "traffic":
                return "「" + route.getTitle() + "」共 " + route.getDays() + " 天，途经城市：" +
                        String.join("、", routeCityNames(ctx)) + "。每个景点详情页底部都能点「导航前往」直接规划路线。";
            case "nearby":
                return "这条线路已经串联了 " + ctx.items.size() + " 个景点：" +
                        String.join("、", spotNames(ctx)) + "。如果想增加景点，可以在「行程」页复制线路后自行调整。";
            case "food":
                return first == null ? "沿线各地都有特色小吃，可以到市区本地人多的店尝鲜。"
                        : foodReply(first);
            case "hotel":
                return first == null ? "建议住市区交通便利的位置，方便第二天继续行程。"
                        : hotelReply(first);
            case "photo":
                return photoReply(first);
            case "hot":
                return "「" + route.getTitle() + "」是官方推荐的热门线路，已有 " +
                        (route.getViews() == null ? 0 : route.getViews()) + " 次浏览，适合" +
                        text(route.getCrowd(), "大多数游客") + "出行。";
            case "intro":
                return "「" + route.getTitle() + "」：" + text(route.getIntro(), "暂无简介") +
                        "（" + route.getDays() + "天，" + ctx.items.size() + "个景点）";
            case "signin":
                return "每天在「我的 - 签到有礼」签到可得积分，按这条线路游玩时也可以在景点详情页打卡，记录足迹。";
            case "favorite":
                return "在「我的 - 我的收藏」可以收藏喜欢的景点；这条线路的景点都收藏后，推荐会更贴合你的口味。";
            default:
                return "关于「" + route.getTitle() + "」，先给你一个概览：" + itineraryReply(ctx) +
                        " 你还可以问我预算、最佳季节、交通或适合人群。";
        }
    }

    private String itineraryReply(RouteContext ctx) {
        StringBuilder sb = new StringBuilder("「").append(ctx.route.getTitle()).append("」共 ")
                .append(ctx.route.getDays()).append(" 天、").append(ctx.items.size()).append(" 个景点：");
        Map<Integer, List<String>> byDay = new LinkedHashMap<>();
        for (RouteItemVO item : ctx.items) {
            int day = item.getDayIndex() == null ? 1 : item.getDayIndex();
            String name = text(item.getSpotName(), "景点");
            if (item.getNote() != null && !item.getNote().isBlank()) {
                name += "（" + item.getNote() + "）";
            }
            byDay.computeIfAbsent(day, k -> new ArrayList<>()).add(name);
        }
        byDay.forEach((day, names) ->
                sb.append(" 第").append(day).append("天：").append(String.join("、", names)).append("；"));
        sb.append(" 行程节奏已按地理位置顺序安排，可在「行程」页复制后自行调整。");
        return sb.toString();
    }

    private String routeCostReply(RouteContext ctx) {
        BigDecimal tickets = BigDecimal.ZERO;
        for (ScenicSpot s : ctx.spots) {
            if (s.getTicket() != null) {
                tickets = tickets.add(s.getTicket());
            }
        }
        StringBuilder sb = new StringBuilder("「").append(ctx.route.getTitle()).append("」");
        if (ctx.route.getBudget() != null) {
            sb.append("人均预算约 ¥").append(ctx.route.getBudget().stripTrailingZeros().toPlainString()).append("（含住宿与餐饮）；");
        }
        sb.append("沿线景点门票合计约 ¥").append(tickets.stripTrailingZeros().toPlainString()).append("/人。");
        if (ctx.route.getCrowd() != null) {
            sb.append("适合").append(ctx.route.getCrowd()).append("出行。");
        }
        sb.append("门票可在景点详情页「立即预约」，部分景点免票。");
        return sb.toString();
    }

    private String routeSeasonReply(RouteContext ctx) {
        Set<String> seasons = new LinkedHashSet<>();
        for (ScenicSpot s : ctx.spots) {
            if (s.getSeasonTags() != null && !s.getSeasonTags().isBlank()) {
                seasons.addAll(List.of(s.getSeasonTags().split(",")));
            }
        }
        if (seasons.isEmpty()) {
            return "这条线路四季皆可，春秋（3-5 月、9-11 月）体感最舒适。";
        }
        return "「" + ctx.route.getTitle() + "」沿线景点适合的季节：" + String.join("、", seasons) +
                "；出发前可以在「景区公告」页查看限流与临时闭园通知。";
    }

    private String routeOpenTimeReply(RouteContext ctx) {
        List<String> parts = new ArrayList<>();
        for (ScenicSpot s : ctx.spots) {
            if (s.getOpenTime() != null && !s.getOpenTime().isBlank()) {
                parts.add(s.getName() + " " + s.getOpenTime());
                if (parts.size() >= 3) {
                    break;
                }
            }
        }
        if (parts.isEmpty()) {
            return "「" + ctx.route.getTitle() + "」沿线景点的开放时间以详情页为准，节假日可能调整，出发前可在「景区公告」页确认。";
        }
        return "「" + ctx.route.getTitle() + "」沿线主要景点开放时间：" + String.join("；", parts) +
                "。节假日可能调整或限流，出发前建议在「景区公告」页确认。";
    }

    private String routeNoticeReply(RouteContext ctx) {
        List<Integer> spotIds = ctx.items.stream().map(RouteItemVO::getSpotId).distinct().toList();
        if (spotIds.isEmpty()) {
            return "这条线路暂时没有关联公告，可以在「景区公告」页查看全省的活动和交通提醒。";
        }
        List<Notice> notices = noticeMapper.selectList(new QueryWrapper<Notice>()
                .eq("status", 1).in("spot_id", spotIds)
                .orderByDesc("publish_at").last("LIMIT 3"));
        if (notices.isEmpty()) {
            return "与「" + ctx.route.getTitle() + "」相关的景点暂时没有新公告，可以在「景区公告」页查看全省通知。";
        }
        List<String> titles = new ArrayList<>();
        for (Notice n : notices) {
            titles.add("《" + n.getTitle() + "》");
        }
        return "与「" + ctx.route.getTitle() + "」相关的最新公告：" + String.join("、", titles) +
                "。完整内容可以在「景区公告」页查看。";
    }

    private String routeCrowdReply(RouteContext ctx, String q) {
        String crowd = ctx.route.getCrowd();
        boolean withKid = containsAny(q, "小孩", "孩子", "亲子", "带娃");
        if (crowd == null || crowd.isBlank()) {
            return withKid
                    ? "这条线路没有特别标注亲子，带小孩建议每天少安排一个景点，避开爬山和长时间徒步，并提前确认景区是否有儿童票。"
                    : "这条线路没有特别标注适宜人群，整体适合大多数游客，可按体力适当增减每天安排的景点。";
        }
        StringBuilder sb = new StringBuilder("「").append(ctx.route.getTitle())
                .append("」标注的适宜人群：").append(crowd.replace(",", "、")).append("。");
        if (withKid) {
            if (crowd.contains("亲子")) {
                sb.append("线路适合带孩子出行，但仍建议避开正午高温时段，并提前预约门票。");
            } else {
                sb.append("线路未特别标注亲子，带小孩建议放慢节奏、减少爬山和长时间徒步。");
            }
        } else {
            sb.append("你可以根据自己的出行人群选择；带老人或小孩时建议放慢节奏。");
        }
        return sb.toString();
    }

    private List<String> routeCityNames(RouteContext ctx) {
        List<String> cities = new ArrayList<>();
        for (RouteItemVO item : ctx.items) {
            String city = text(item.getCityName(), "");
            if (!city.isEmpty() && !cities.contains(city)) {
                cities.add(city);
            }
        }
        return cities.isEmpty() ? List.of("广西") : cities;
    }

    private List<String> spotNames(RouteContext ctx) {
        List<String> names = new ArrayList<>();
        for (RouteItemVO item : ctx.items) {
            if (item.getSpotName() != null) {
                names.add(item.getSpotName());
            }
        }
        return names;
    }

    private record RouteContext(Route route, List<RouteItemVO> items, List<ScenicSpot> spots) {
    }

    /** 关键词意图识别：先匹配具体业务，再落到简介与兜底 */
    private String detectIntent(String q) {
        if (q.isEmpty()) {
            return "fallback";
        }
        if (containsAny(q, "你好", "您好", "hi", "hello", "在吗", "你是谁", "你是")) {
            return "greeting";
        }
        if (containsAny(q, "门票", "票价", "价格", "多少钱", "购票", "买票", "预约")) {
            return "ticket";
        }
        if (containsAny(q, "几点", "开放时间", "营业时间", "关门", "闭馆", "开到")) {
            return "time";
        }
        if (containsAny(q, "怎么去", "交通", "路线怎么", "地址", "导航", "地铁", "公交", "自驾", "停车", "在哪")) {
            return "traffic";
        }
        if (containsAny(q, "小孩", "孩子", "亲子", "带娃", "老人", "长辈", "父母", "情侣", "适合谁", "适合什么", "什么人群")) {
            return "crowd";
        }
        if (containsAny(q, "季节", "什么时候", "几月", "天气", "最佳时间", "适合去")) {
            return "season";
        }
        if (containsAny(q, "玩多久", "游览时间", "一天够", "安排", "玩什么", "怎么玩", "行程推荐")) {
            return "duration";
        }
        if (containsAny(q, "周边", "附近", "同城", "还有什么景点", "顺路", "其他景点")) {
            return "nearby";
        }
        if (containsAny(q, "美食", "好吃", "小吃", "吃什么", "米粉", "特色菜")) {
            return "food";
        }
        if (containsAny(q, "住宿", "住哪", "酒店", "民宿")) {
            return "hotel";
        }
        if (containsAny(q, "公告", "通知", "活动", "限流", "封闭", "施工", "临时")) {
            return "notice";
        }
        if (containsAny(q, "拍照", "机位", "出片", "摄影")) {
            return "photo";
        }
        if (containsAny(q, "签到", "积分")) {
            return "signin";
        }
        if (containsAny(q, "榜单", "排行", "排名")) {
            return "rank";
        }
        if (containsAny(q, "收藏", "打卡")) {
            return "favorite";
        }
        if (containsAny(q, "游记", "笔记", "攻略")) {
            return "note";
        }
        if (containsAny(q, "线路", "行程", "规划")) {
            return "route";
        }
        if (containsAny(q, "热门", "推荐", "好评", "值得玩", "必去")) {
            return "hot";
        }
        if (containsAny(q, "介绍", "简介", "历史", "文化", "是什么", "概况", "值得去",
                "多少个景点", "景点数量", "多少个景区", "收录了")) {
            return "intro";
        }
        return "fallback";
    }

    /** 按意图组织回答 */
    private String reply(String intent, ScenicSpot spot, String q) {
        String name = spot != null ? spot.getName() : "广西";
        switch (intent) {
            case "greeting":
                return spot != null
                        ? "你好，我是" + name + "的 AI 导游，熟悉这里的门票、开放时间、交通和周边玩法，你想先了解哪方面？"
                        : "你好，我是云游广西的 AI 导游，可以帮你了解景点、门票、交通、季节和平台功能，想问点什么？";
            case "ticket":
                return ticketReply(spot);
            case "time":
                if (spot == null) {
                    return "每个景点的开放时间都写在详情页，出发前也可以在「景区公告」页查看限流或临时闭园通知。";
                }
                return "「" + name + "」开放时间：" + text(spot.getOpenTime(), "暂未公布") +
                        "。节假日可能调整或限流，出发前建议在「景区公告」页确认最新通知。";
            case "traffic":
                return trafficReply(spot);
            case "season":
                return seasonReply(spot);
            case "crowd":
                if (spot == null) {
                    return "带小孩或老人出行，建议选择亲子乐园、海岛和古镇类景点，每天安排 2~3 个景点并及时休息。";
                }
                return "带小孩游玩「" + name + "」建议避开正午高温时段，提前确认儿童票和推车能否入园；带老人则建议放慢节奏，预留休息时间。";
            case "duration":
                if (spot == null) {
                    return "多数景点预留 2~3 小时即可；涠洲岛、德天瀑布、龙脊梯田这类大景区建议安排半天到一天，行程可以在「行程」页串成线路。";
                }
                return "游览「" + name + "」一般预留 2~3 小时；如果是涠洲岛、德天瀑布、龙脊梯田这类大景区，建议安排半天到一天，并提前在「行程」页规划路线。";
            case "nearby":
                return nearbyReply(spot);
            case "food":
                return foodReply(spot);
            case "hotel":
                return hotelReply(spot);
            case "notice":
                return noticeReply(spot);
            case "photo":
                return photoReply(spot);
            case "signin":
                return "在「我的 - 签到有礼」每天可签到一次：基础 5 积分，连续签到每到第 7 天及之后的 7 的倍数再额外 +5 积分，累计积分会显示在个人中心。";
            case "rank":
                return "「旅行榜单」包含热门、收藏、打卡、口碑四个榜单，各展示前 20 名，点击条目可以直接进入景点详情。";
            case "favorite":
                return "在景点详情页底部可以收藏和打卡：收藏的景点会出现在「我的 - 我的收藏」，打卡记录在「我的 - 我的足迹」。";
            case "note":
                return "在「行程」页可以发布旅行笔记，支持封面图和最多 9 张配图；发布后可在「探索」页的游记列表查看。";
            case "route":
                return "在「行程」页点新建线路，按天添加景点就能生成行程，保存后可随时编辑，也能把线路分享给同行的人。";
            case "hot":
                return hotReply(spot);
            case "intro":
                if (spot == null) {
                    long spotCount = spotMapper.selectCount(new QueryWrapper<ScenicSpot>().eq("status", 1));
                    return "云游广西收录了全区 14 个地市、" + spotCount + " 个景点，覆盖山水、海岛、梯田、溶洞、人文等类型，可以在「探索」页按城市或主题筛选。";
                }
                return "「" + name + "」简介：" + text(spot.getIntro(), "暂无简介，可以先看看游客点评。");
            default:
                if (spot == null) {
                    return "我还没完全听懂。你可以问我：门票与预约、开放时间、交通与导航、最佳季节、周边景点，或者签到积分、榜单等平台功能。";
                }
                String intro = text(spot.getIntro(), "");
                String brief = intro.length() > 70 ? intro.substring(0, 70) + "……" : intro;
                return "关于「" + name + "」，先给你一个概览：" + (brief.isEmpty() ? "暂无简介。" : brief) +
                        " 你还可以问我门票、开放时间、交通、最佳季节或周边景点。";
        }
    }

    private String ticketReply(ScenicSpot spot) {
        if (spot == null) {
            return "预约流程：进入景点详情页 → 点「立即预约」→ 选游玩日期、人数并填联系人 → 提交订单，之后可在「我的 - 我的订单」查看、取消或核销。";
        }
        BigDecimal ticket = spot.getTicket();
        if (ticket != null && ticket.compareTo(BigDecimal.ZERO) > 0) {
            return "「" + spot.getName() + "」门票 ¥" + ticket.stripTrailingZeros().toPlainString() +
                    "/人，不含景区内二次消费。在详情页点「立即预约」，选日期、人数和联系人即可下单，订单可在「我的 - 我的订单」查看或取消。";
        }
        return "「" + spot.getName() + "」目前免门票，开放时间：" + text(spot.getOpenTime(), "暂未公布") +
                "。在详情页点「免费预约」登记即可，订单同样可在「我的 - 我的订单」查看。";
    }

    private String trafficReply(ScenicSpot spot) {
        if (spot == null) {
            return "在景点详情页底部点「导航前往」会直接打开地图并规划路线；也可以到「附近景点」页按距离挑选。";
        }
        String city = text(assembler.cityNameMap().get(spot.getCityId()), "广西");
        String address = text(spot.getAddress(), "");
        String traffic = text(spot.getTraffic(), "");
        String place;
        if (address.isEmpty()) {
            place = city;
        } else if (address.contains(city)) {
            place = address;
        } else {
            place = city + " " + address;
        }
        StringBuilder sb = new StringBuilder("「").append(spot.getName()).append("」位于").append(place).append("。");
        if (!traffic.isEmpty()) {
            sb.append("交通指引：").append(traffic).append("。");
        }
        sb.append("在详情页底部点「导航前往」会打开地图直接规划路线。");
        return sb.toString();
    }

    private String seasonReply(ScenicSpot spot) {
        if (spot == null) {
            return "广西整体春秋（3-5 月、9-11 月）最舒适：德天瀑布 6-10 月水量最大，涠洲岛适合 4-11 月，龙脊梯田 5-6 月灌水、9-10 月金黄。";
        }
        String best = text(spot.getBestSeason(), "全年适合");
        String tags = text(spot.getSeasonTags(), "");
        StringBuilder sb = new StringBuilder("「").append(spot.getName()).append("」最佳游玩季节：").append(best);
        if (!tags.isEmpty()) {
            sb.append("（季节标签：").append(tags).append("）");
        }
        sb.append("。旺季建议错峰出行并提前预约门票。");
        return sb.toString();
    }

    private String nearbyReply(ScenicSpot spot) {
        if (spot == null) {
            return "打开「附近景点」页，授权定位后会按直线距离由近到远推荐；也可以在「探索」页按城市或主题筛选。";
        }
        List<ScenicSpot> others = spotMapper.selectList(new QueryWrapper<ScenicSpot>()
                .eq("status", 1).eq("city_id", spot.getCityId()).ne("id", spot.getId())
                .orderByDesc("views").last("LIMIT 3"));
        if (others.isEmpty()) {
            return "「" + spot.getName() + "」同城暂时没有其他上架景点，可以在「附近景点」页扩大范围查看周边城市。";
        }
        Set<String> names = new LinkedHashSet<>();
        for (ScenicSpot s : others) {
            names.add(s.getName());
        }
        return "从「" + spot.getName() + "」出发，同城还可以去：" + String.join("、", names) +
                "。在「附近景点」页可以按距离查看全部推荐。";
    }

    private String foodReply(ScenicSpot spot) {
        String city = spot == null ? "" : text(assembler.cityNameMap().get(spot.getCityId()), "");
        String shortCity = city.endsWith("市") ? city.substring(0, city.length() - 1) : city;
        String local;
        switch (shortCity) {
            case "南宁" -> local = "老友粉、柠檬鸭、粉饺和酸嘢";
            case "柳州" -> local = "螺蛳粉、融水滤粉和螺蛳鸭脚煲";
            case "桂林" -> local = "桂林米粉、啤酒鱼和荔浦芋扣肉";
            case "北海" -> local = "海鲜、虾饼和侨港糖水";
            default -> local = "桂林米粉、螺蛳粉、老友粉、酸嘢和油茶";
        }
        if (spot == null) {
            return "广西风味可以试试" + local + "，各地口味差别挺大，建议在本地小店尝鲜。";
        }
        return "游玩「" + spot.getName() + "」后，可以在" + (city.isEmpty() ? "周边" : city + "一带") +
                "尝尝" + local + "；景区内餐饮价格偏高，建议到市区或本地人多的店。";
    }

    private String hotelReply(ScenicSpot spot) {
        if (spot == null) {
            return "建议住在市区交通枢纽附近，周边景区当天往返；海岛、梯田这类景区可以住一晚，方便看日出和夜景。";
        }
        String city = text(assembler.cityNameMap().get(spot.getCityId()), "当地");
        return "在" + city + "游玩，建议住在市区或「" + spot.getName() +
                "」周边，交通和餐饮更方便；旺季和节假日房价上涨明显，最好提前预订。";
    }

    private String noticeReply(ScenicSpot spot) {
        if (spot == null) {
            return "在「景区公告」页可以按公告、活动、交通三类查看最新通知，重要公告会标红展示。";
        }
        List<Notice> notices = noticeMapper.selectList(new QueryWrapper<Notice>()
                .eq("status", 1).eq("spot_id", spot.getId())
                .orderByDesc("publish_at").last("LIMIT 2"));
        if (notices.isEmpty()) {
            return "「" + spot.getName() + "」暂时没有新的公告，可以在「景区公告」页查看全省的活动和交通提醒。";
        }
        List<String> titles = new ArrayList<>();
        for (Notice n : notices) {
            titles.add("《" + n.getTitle() + "》");
        }
        return "「" + spot.getName() + "」最新公告：" + String.join("、", titles) +
                "。完整内容可以在「景区公告」页查看。";
    }

    private String hotReply(ScenicSpot spot) {
        if (spot != null) {
            return nearbyReply(spot);
        }
        List<ScenicSpot> tops = spotMapper.selectList(new QueryWrapper<ScenicSpot>()
                .eq("status", 1).orderByDesc("views").last("LIMIT 3"));
        if (tops.isEmpty()) {
            return "暂时还没有上架景点，可以稍后再看看。";
        }
        Set<String> names = new LinkedHashSet<>();
        for (ScenicSpot s : tops) {
            names.add(s.getName());
        }
        return "目前最热门的是：" + String.join("、", names) +
                "。可以在「探索」页按城市、主题或季节筛选更多景点，也能在「旅行榜单」看热门和口碑排名。";
    }

    private String photoReply(ScenicSpot spot) {
        if (spot == null) {
            return "拍照建议选清晨或日落前 1 小时，光线柔和人也少；山水类景点用广角，人文类适合走近拍细节。";
        }
        return "拍「" + spot.getName() + "」建议清晨或日落前 1 小时，光线柔和、游客也少；山水全景用广角，人文建筑走近拍细节。" +
                "景区内注意标识，不要越过护栏或进入未开放区域。";
    }

    private static boolean containsAny(String q, String... keywords) {
        for (String kw : keywords) {
            if (q.contains(kw)) {
                return true;
            }
        }
        return false;
    }

    private static String normalize(String question) {
        if (question == null) {
            return "";
        }
        return question.trim().toLowerCase().replaceAll("[\\s\\u3000]+", "");
    }

    private static String text(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
