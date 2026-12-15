package com.gx.tour.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.gx.tour.common.BusinessException;
import com.gx.tour.dto.Requests;
import com.gx.tour.entity.City;
import com.gx.tour.entity.Favorite;
import com.gx.tour.entity.Route;
import com.gx.tour.entity.RouteItem;
import com.gx.tour.entity.ScenicSpot;
import com.gx.tour.entity.UserPreference;
import com.gx.tour.mapper.CityMapper;
import com.gx.tour.mapper.FavoriteMapper;
import com.gx.tour.mapper.RouteItemMapper;
import com.gx.tour.mapper.RouteMapper;
import com.gx.tour.mapper.ScenicSpotMapper;
import com.gx.tour.mapper.UserPreferenceMapper;
import com.gx.tour.vo.PreferenceVO;
import com.gx.tour.vo.RouteVO;
import com.gx.tour.vo.SpotCardVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 线路智能推荐：标签匹配 + 季节适配 + 热度 + 预算/天数/人群适配的混合评分。
 * 相似景点推荐使用标签相似度与收藏共现（item-based 协同过滤）。
 */
@Service
public class RecommendService {

    /** 评分权重：标签 40%、季节 20%、热度 25%、行程适配 15% */
    private static final double W_TAG = 40;
    private static final double W_SEASON = 20;
    private static final double W_HOT = 25;
    private static final double W_FIT = 15;

    private final RouteMapper routeMapper;
    private final RouteItemMapper routeItemMapper;
    private final ScenicSpotMapper spotMapper;
    private final FavoriteMapper favoriteMapper;
    private final UserPreferenceMapper preferenceMapper;
    private final CityMapper cityMapper;
    private final RouteService routeService;
    private final SpotAssembler assembler;

    public RecommendService(RouteMapper routeMapper, RouteItemMapper routeItemMapper,
                            ScenicSpotMapper spotMapper, FavoriteMapper favoriteMapper,
                            UserPreferenceMapper preferenceMapper, CityMapper cityMapper,
                            RouteService routeService, SpotAssembler assembler) {
        this.routeMapper = routeMapper;
        this.routeItemMapper = routeItemMapper;
        this.spotMapper = spotMapper;
        this.favoriteMapper = favoriteMapper;
        this.preferenceMapper = preferenceMapper;
        this.cityMapper = cityMapper;
        this.routeService = routeService;
        this.assembler = assembler;
    }

    /** 读取已保存的偏好，未填写返回 null */
    public PreferenceVO preference(Integer userId) {
        UserPreference pref = preferenceMapper.selectOne(new QueryWrapper<UserPreference>()
                .eq("user_id", userId).last("LIMIT 1"));
        return pref == null ? null : toPreferenceVO(pref);
    }

    /** 保存（或覆盖）用户偏好 */
    public PreferenceVO savePreference(Integer userId, Requests.RecommendPreference req) {
        UserPreference pref = preferenceMapper.selectOne(new QueryWrapper<UserPreference>()
                .eq("user_id", userId).last("LIMIT 1"));
        if (pref == null) {
            pref = new UserPreference();
            pref.setUserId(userId);
        }
        pref.setTags(joinTags(req.tags()));
        pref.setDays(req.days());
        pref.setBudget(req.budget());
        pref.setCrowd(req.crowd());
        pref.setCityId(req.cityId());
        if (pref.getId() == null) {
            preferenceMapper.insert(pref);
        } else {
            preferenceMapper.updateById(pref);
        }
        return toPreferenceVO(pref);
    }

    /**
     * 推荐线路：显式传入的条件优先，未传时使用登录用户已保存的偏好。
     */
    public List<RouteVO> recommendRoutes(Integer userId, String tags, Integer days,
                                         BigDecimal budget, String crowd, Integer cityId) {
        UserPreference saved = userId == null ? null : preferenceMapper.selectOne(
                new QueryWrapper<UserPreference>().eq("user_id", userId).last("LIMIT 1"));

        Set<String> prefTags = new LinkedHashSet<>(splitTags(tags));
        if (prefTags.isEmpty() && saved != null) {
            prefTags.addAll(splitTags(saved.getTags()));
        }
        Integer prefDays = days != null ? days : (saved == null ? null : saved.getDays());
        BigDecimal prefBudget = budget != null ? budget : (saved == null ? null : saved.getBudget());
        String prefCrowd = isBlank(crowd) ? (saved == null ? null : saved.getCrowd()) : crowd.trim();
        Integer prefCity = cityId != null ? cityId : (saved == null ? null : saved.getCityId());

        List<Route> routes = routeMapper.selectList(new QueryWrapper<Route>()
                .eq("is_official", 1).orderByDesc("views").orderByDesc("id"));
        if (routes.isEmpty()) {
            return new ArrayList<>();
        }
        List<RouteVO> vos = routeService.enrich(routes);

        List<Integer> routeIds = routes.stream().map(Route::getId).toList();
        List<RouteItem> items = routeItemMapper.selectList(new QueryWrapper<RouteItem>()
                .in("route_id", routeIds));
        Map<Integer, List<Integer>> spotIdsByRoute = new HashMap<>();
        for (RouteItem item : items) {
            spotIdsByRoute.computeIfAbsent(item.getRouteId(), k -> new ArrayList<>()).add(item.getSpotId());
        }
        Set<Integer> allSpotIds = items.stream().map(RouteItem::getSpotId).collect(Collectors.toSet());
        Map<Integer, ScenicSpot> spotMap = new HashMap<>();
        if (!allSpotIds.isEmpty()) {
            for (ScenicSpot s : spotMapper.selectList(new QueryWrapper<ScenicSpot>().in("id", allSpotIds))) {
                spotMap.put(s.getId(), s);
            }
        }

        int maxViews = routes.stream().map(r -> r.getViews() == null ? 0 : r.getViews())
                .max(Integer::compareTo).orElse(1);
        Map<Integer, Integer> favSum = new HashMap<>();
        int maxFav = 0;
        for (Route route : routes) {
            int sum = 0;
            for (Integer sid : spotIdsByRoute.getOrDefault(route.getId(), List.of())) {
                ScenicSpot s = spotMap.get(sid);
                sum += s == null || s.getFavoriteCount() == null ? 0 : s.getFavoriteCount();
            }
            favSum.put(route.getId(), sum);
            maxFav = Math.max(maxFav, sum);
        }

        String season = currentSeason();
        Map<Integer, Integer> hotRank = hotRank(vos);

        double tagWeight = prefTags.isEmpty() ? 0 : W_TAG;
        double fitWeight = (prefDays != null || prefBudget != null || !isBlank(prefCrowd) || prefCity != null)
                ? W_FIT : 0;
        double totalWeight = tagWeight + W_SEASON + W_HOT + fitWeight;

        for (RouteVO vo : vos) {
            List<Integer> sids = spotIdsByRoute.getOrDefault(vo.getId(), List.of());
            double tagScore = tagSim(vo.getTags(), prefTags);
            double seasonScore = seasonScore(sids, spotMap, season);
            double hotScore = hotScore(vo, favSum, maxViews, maxFav, hotRank);
            double fitScore = fitScore(vo, prefDays, prefBudget, prefCrowd, prefCity);

            double total = (tagScore * tagWeight + seasonScore * W_SEASON
                    + hotScore * W_HOT + fitScore * fitWeight) / totalWeight;
            vo.setMatchScore((int) Math.round(total * 100));
            vo.setRecommendReason(reason(vo, prefTags, prefDays, prefBudget, prefCrowd, prefCity,
                    seasonScore, hotRank));
        }
        vos.sort(Comparator.comparing(RouteVO::getMatchScore, Comparator.reverseOrder())
                .thenComparing(vo -> vo.getViews() == null ? 0 : vo.getViews(), Comparator.reverseOrder()));
        return vos;
    }

    /** 相似景点推荐（共同标签 + 收藏共现） */
    public List<SpotCardVO> similarSpots(Integer spotId, int limit) {
        if (spotId == null) {
            return new ArrayList<>();
        }
        int size = Math.max(1, Math.min(limit, 20));
        ScenicSpot target = spotMapper.selectById(spotId);
        if (target == null || target.getStatus() == null || target.getStatus() != 1) {
            throw BusinessException.notFound("景点不存在");
        }
        List<ScenicSpot> candidates = spotMapper.selectList(new QueryWrapper<ScenicSpot>()
                .eq("status", 1).ne("id", spotId).orderByDesc("views").last("LIMIT 80"));
        if (candidates.isEmpty()) {
            return new ArrayList<>();
        }
        List<SpotCardVO> cards = assembler.toCards(candidates);
        List<Integer> allIds = new ArrayList<>(candidates.stream().map(ScenicSpot::getId).toList());
        allIds.add(spotId);
        Map<Integer, List<String>> tagMap = assembler.tagMap(allIds);
        Set<String> targetTags = new HashSet<>(tagMap.getOrDefault(spotId, List.of()));

        Map<Integer, Integer> coFav = coFavorites(spotId);
        int maxCo = coFav.values().stream().max(Integer::compareTo).orElse(0);
        String cityName = assembler.cityNameMap().get(target.getCityId());

        for (SpotCardVO card : cards) {
            Set<String> tags = new HashSet<>(card.getTags());
            double similarity = jaccard(targetTags, tags);
            double cfScore = maxCo <= 0 ? 0 : coFav.getOrDefault(card.getId(), 0) / (double) maxCo;
            double sameCity = card.getCityId() != null && card.getCityId().equals(target.getCityId()) ? 1 : 0;
            double score = similarity * 0.6 + cfScore * 0.3 + sameCity * 0.1;
            card.setMatchScore((int) Math.round(score * 100));
            card.setRecommendReason(spotReason(target, card, targetTags, tags, cfScore, sameCity, cityName));
        }
        cards.sort(Comparator.comparing(SpotCardVO::getMatchScore, Comparator.reverseOrder())
                .thenComparing(card -> card.getViews() == null ? 0 : card.getViews(), Comparator.reverseOrder()));
        return cards.size() > size ? cards.subList(0, size) : cards;
    }

    // ------------------------------------------------------------ 评分与理由

    private double tagSim(List<String> routeTags, Set<String> prefTags) {
        if (prefTags.isEmpty() || routeTags == null || routeTags.isEmpty()) {
            return 0;
        }
        int hit = 0;
        for (String tag : prefTags) {
            if (routeTags.contains(tag)) {
                hit++;
            }
        }
        return hit / (double) prefTags.size();
    }

    private double seasonScore(List<Integer> spotIds, Map<Integer, ScenicSpot> spotMap, String season) {
        if (spotIds.isEmpty()) {
            return 0;
        }
        int hit = 0;
        for (Integer sid : spotIds) {
            ScenicSpot s = spotMap.get(sid);
            if (s != null && s.getSeasonTags() != null && s.getSeasonTags().contains(season)) {
                hit++;
            }
        }
        return hit / (double) spotIds.size();
    }

    private double hotScore(RouteVO vo, Map<Integer, Integer> favSum, int maxViews, int maxFav,
                            Map<Integer, Integer> hotRank) {
        double viewsScore = maxViews <= 0 ? 0 : (vo.getViews() == null ? 0 : vo.getViews()) / (double) maxViews;
        double favScore = maxFav <= 0 ? 0 : favSum.getOrDefault(vo.getId(), 0) / (double) maxFav;
        int rank = hotRank.getOrDefault(vo.getId(), 10);
        double rankScore = rank <= 3 ? 1 : rank <= 6 ? 0.7 : 0.4;
        return viewsScore * 0.5 + favScore * 0.3 + rankScore * 0.2;
    }

    private double fitScore(RouteVO vo, Integer prefDays, BigDecimal prefBudget,
                            String prefCrowd, Integer prefCity) {
        List<Double> parts = new ArrayList<>();
        if (prefDays != null) {
            double diff = Math.abs((vo.getDays() == null ? 1 : vo.getDays()) - prefDays);
            parts.add(1 - Math.min(1, diff / 4.0));
        }
        if (prefBudget != null && prefBudget.compareTo(BigDecimal.ZERO) > 0 && vo.getBudget() != null) {
            double gap = Math.abs(vo.getBudget().subtract(prefBudget).doubleValue());
            parts.add(1 - Math.min(1, gap / prefBudget.doubleValue()));
        }
        if (!isBlank(prefCrowd)) {
            parts.add(vo.getCrowd() != null && vo.getCrowd().contains(prefCrowd) ? 1 : 0.4);
        }
        if (prefCity != null) {
            parts.add(vo.getCityId() != null && vo.getCityId().equals(prefCity) ? 1 : 0.35);
        }
        if (parts.isEmpty()) {
            return 0.5;
        }
        return parts.stream().mapToDouble(Double::doubleValue).average().orElse(0.5);
    }

    private String reason(RouteVO vo, Set<String> prefTags, Integer prefDays, BigDecimal prefBudget,
                          String prefCrowd, Integer prefCity, double seasonScore,
                          Map<Integer, Integer> hotRank) {
        List<String> reasons = new ArrayList<>();
        if (!prefTags.isEmpty() && vo.getTags() != null) {
            List<String> matched = new ArrayList<>();
            for (String tag : prefTags) {
                if (vo.getTags().contains(tag)) {
                    matched.add(tag);
                }
            }
            if (!matched.isEmpty()) {
                reasons.add("契合你的「" + String.join("、", matched) + "」偏好");
            }
        }
        if (!isBlank(prefCrowd) && vo.getCrowd() != null && vo.getCrowd().contains(prefCrowd)) {
            reasons.add("适合" + prefCrowd + "出行");
        }
        if (prefDays != null && vo.getDays() != null && Math.abs(vo.getDays() - prefDays) <= 1) {
            reasons.add(vo.getDays() + "天行程与你的计划接近");
        }
        if (prefBudget != null && vo.getBudget() != null && vo.getBudget().compareTo(prefBudget) <= 0) {
            reasons.add("人均约" + vo.getBudget().setScale(0, RoundingMode.HALF_UP).toPlainString() + "元，在预算内");
        }
        if (prefCity != null && vo.getCityId() != null && vo.getCityId().equals(prefCity)
                && vo.getCityName() != null) {
            reasons.add("目的地为" + vo.getCityName());
        }
        if (seasonScore >= 0.6) {
            reasons.add("当前季节适合游玩");
        }
        if (hotRank.getOrDefault(vo.getId(), 10) <= 3 && reasons.size() < 3) {
            reasons.add("平台热门线路");
        }
        if (reasons.isEmpty()) {
            return "综合热度、季节与线路品质推荐";
        }
        return String.join("；", reasons.size() > 3 ? reasons.subList(0, 3) : reasons);
    }

    private String spotReason(ScenicSpot target, SpotCardVO card, Set<String> targetTags,
                              Set<String> tags, double cfScore, double sameCity, String cityName) {
        List<String> reasons = new ArrayList<>();
        List<String> shared = new ArrayList<>();
        for (String tag : targetTags) {
            if (tags.contains(tag)) {
                shared.add(tag);
            }
        }
        if (!shared.isEmpty()) {
            reasons.add("同属" + String.join("、", shared));
        }
        if (cfScore > 0) {
            reasons.add("收藏该景点的人也收藏了它");
        }
        if (sameCity == 1 && cityName != null) {
            reasons.add("同在" + cityName);
        }
        if (reasons.isEmpty()) {
            reasons.add("热度较高，值得一游");
        }
        return String.join("；", reasons.size() > 2 ? reasons.subList(0, 2) : reasons);
    }

    private Map<Integer, Integer> coFavorites(Integer spotId) {
        Map<Integer, Integer> counts = new HashMap<>();
        List<Integer> users = favoriteMapper.selectList(new QueryWrapper<Favorite>()
                        .eq("spot_id", spotId)).stream()
                .map(Favorite::getUserId).distinct().toList();
        if (users.isEmpty()) {
            return counts;
        }
        List<Favorite> others = favoriteMapper.selectList(new QueryWrapper<Favorite>()
                .in("user_id", users).ne("spot_id", spotId));
        for (Favorite f : others) {
            counts.merge(f.getSpotId(), 1, Integer::sum);
        }
        return counts;
    }

    private Map<Integer, Integer> hotRank(List<RouteVO> vos) {
        Map<Integer, Integer> rank = new HashMap<>();
        List<RouteVO> sorted = vos.stream()
                .sorted(Comparator.comparing((RouteVO v) -> v.getViews() == null ? 0 : v.getViews())
                        .reversed())
                .toList();
        for (int i = 0; i < sorted.size(); i++) {
            rank.put(sorted.get(i).getId(), i + 1);
        }
        return rank;
    }

    // ------------------------------------------------------------ 工具

    private PreferenceVO toPreferenceVO(UserPreference pref) {
        PreferenceVO vo = new PreferenceVO();
        vo.setTags(splitTags(pref.getTags()));
        vo.setDays(pref.getDays());
        vo.setBudget(pref.getBudget());
        vo.setCrowd(pref.getCrowd());
        vo.setCityId(pref.getCityId());
        Map<Integer, String> cityNames = cityMapper.selectList(null).stream()
                .collect(Collectors.toMap(City::getId, City::getName, (a, b) -> a));
        vo.setCityName(cityNames.get(pref.getCityId()));
        return vo;
    }

    private static List<String> splitTags(String csv) {
        List<String> list = new ArrayList<>();
        if (csv == null || csv.isBlank()) {
            return list;
        }
        for (String part : csv.split(",")) {
            String item = part.trim();
            if (!item.isEmpty() && !list.contains(item)) {
                list.add(item);
            }
        }
        return list;
    }

    private static String joinTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return null;
        }
        return tags.stream().filter(t -> t != null && !t.isBlank()).map(String::trim)
                .collect(Collectors.joining(","));
    }

    private static double jaccard(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0;
        }
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        Set<String> inter = new HashSet<>(a);
        inter.retainAll(b);
        return inter.size() / (double) union.size();
    }

    private static String currentSeason() {
        int month = LocalDate.now().getMonthValue();
        return month >= 3 && month <= 5 ? "春" : month >= 6 && month <= 8 ? "夏"
                : month >= 9 && month <= 11 ? "秋" : "冬";
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
