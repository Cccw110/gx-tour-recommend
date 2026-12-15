package com.gx.tour.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.gx.tour.common.BusinessException;
import com.gx.tour.dto.Requests;
import com.gx.tour.entity.City;
import com.gx.tour.entity.Route;
import com.gx.tour.entity.RouteItem;
import com.gx.tour.entity.ScenicSpot;
import com.gx.tour.entity.User;
import com.gx.tour.mapper.CityMapper;
import com.gx.tour.mapper.RouteItemMapper;
import com.gx.tour.mapper.RouteMapper;
import com.gx.tour.mapper.ScenicSpotMapper;
import com.gx.tour.mapper.UserMapper;
import com.gx.tour.vo.RouteDetailVO;
import com.gx.tour.vo.RouteItemVO;
import com.gx.tour.vo.RouteVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 线路（攻略）服务
 */
@Service
public class RouteService {

    private final RouteMapper routeMapper;
    private final RouteItemMapper routeItemMapper;
    private final ScenicSpotMapper spotMapper;
    private final UserMapper userMapper;
    private final CityMapper cityMapper;

    public RouteService(RouteMapper routeMapper, RouteItemMapper routeItemMapper,
                        ScenicSpotMapper spotMapper, UserMapper userMapper, CityMapper cityMapper) {
        this.routeMapper = routeMapper;
        this.routeItemMapper = routeItemMapper;
        this.spotMapper = spotMapper;
        this.userMapper = userMapper;
        this.cityMapper = cityMapper;
    }

    /** 官方推荐线路 */
    public List<RouteVO> official() {
        List<Route> routes = routeMapper.selectList(new QueryWrapper<Route>()
                .eq("is_official", 1).orderByDesc("views").orderByDesc("id"));
        return enrich(routes);
    }

    /** 我的线路 */
    public List<RouteVO> mine(Integer userId) {
        List<Route> routes = routeMapper.selectList(new QueryWrapper<Route>()
                .eq("user_id", userId).orderByDesc("created_at"));
        return enrich(routes);
    }

    /** 线路详情 */
    public RouteDetailVO detail(Integer id) {
        Route route = routeMapper.selectById(id);
        if (route == null) {
            throw BusinessException.notFound("线路不存在");
        }
        List<RouteItemVO> items = routeItemMapper.selectDetailByRouteId(id);

        RouteDetailVO detail = new RouteDetailVO();
        detail.setRoute(enrich(List.of(route)).get(0));
        detail.setItems(items);

        Map<Integer, List<RouteItemVO>> grouped = new LinkedHashMap<>();
        for (RouteItemVO item : items) {
            grouped.computeIfAbsent(item.getDayIndex(), k -> new ArrayList<>()).add(item);
        }
        List<RouteDetailVO.DayPlan> dayPlans = new ArrayList<>();
        grouped.forEach((day, list) -> {
            RouteDetailVO.DayPlan plan = new RouteDetailVO.DayPlan();
            plan.setDayIndex(day);
            plan.setItems(list);
            dayPlans.add(plan);
        });
        detail.setDayPlans(dayPlans);
        return detail;
    }

    /** 用户保存自己的线路 */
    @Transactional
    public Integer save(Integer userId, Requests.RouteSave req) {
        validateItems(req.items());
        Route route = new Route();
        route.setUserId(userId);
        route.setTitle(req.title().trim());
        route.setDays(req.days() == null || req.days() < 1 ? calcDays(req.items()) : req.days());
        route.setIntro(req.intro());
        route.setIsOfficial(0);
        route.setViews(0);
        route.setCoverUrl(coverOf(req.items()));
        routeMapper.insert(route);
        saveItems(route.getId(), req.items());
        return route.getId();
    }

    /** 更新自己的线路 */
    @Transactional
    public void update(Integer userId, Integer routeId, Requests.RouteSave req) {
        Route route = requireOwned(userId, routeId);
        validateItems(req.items());
        route.setTitle(req.title().trim());
        route.setDays(req.days() == null || req.days() < 1 ? calcDays(req.items()) : req.days());
        route.setIntro(req.intro());
        route.setCoverUrl(coverOf(req.items()));
        routeMapper.updateById(route);
        routeItemMapper.delete(new QueryWrapper<RouteItem>().eq("route_id", routeId));
        saveItems(routeId, req.items());
    }

    @Transactional
    public void delete(Integer userId, Integer routeId) {
        requireOwned(userId, routeId);
        routeItemMapper.delete(new QueryWrapper<RouteItem>().eq("route_id", routeId));
        routeMapper.deleteById(routeId);
    }

    /** 由后台维护，不限归属 */
    @Transactional
    public void deleteByAdmin(Integer routeId) {
        routeItemMapper.delete(new QueryWrapper<RouteItem>().eq("route_id", routeId));
        routeMapper.deleteById(routeId);
    }

    public RouteVO toVO(Route route) {
        return enrich(List.of(route)).get(0);
    }

    private Route requireOwned(Integer userId, Integer routeId) {
        Route route = routeMapper.selectById(routeId);
        if (route == null) {
            throw BusinessException.notFound("线路不存在");
        }
        if (!userId.equals(route.getUserId())) {
            throw BusinessException.forbidden("只能操作自己创建的线路");
        }
        return route;
    }

    private void validateItems(List<Requests.RouteItemSave> items) {
        if (items == null || items.isEmpty()) {
            throw new BusinessException("请至少添加一个景点到线路中");
        }
    }

    private int calcDays(List<Requests.RouteItemSave> items) {
        return items.stream()
                .map(i -> i.dayIndex() == null ? 1 : i.dayIndex())
                .max(Integer::compareTo)
                .orElse(1);
    }

    private String coverOf(List<Requests.RouteItemSave> items) {
        List<Integer> ids = items.stream().map(Requests.RouteItemSave::spotId).toList();
        return spotMapper.selectList(new QueryWrapper<ScenicSpot>().in("id", ids)).stream()
                .map(ScenicSpot::getCoverUrl)
                .filter(u -> u != null && !u.isBlank())
                .findFirst()
                .orElse(null);
    }

    private void saveItems(Integer routeId, List<Requests.RouteItemSave> items) {
        int index = 0;
        for (Requests.RouteItemSave item : items) {
            RouteItem entity = new RouteItem();
            entity.setRouteId(routeId);
            entity.setSpotId(item.spotId());
            entity.setDayIndex(item.dayIndex() == null ? 1 : item.dayIndex());
            entity.setSort(item.sort() == null ? index : item.sort());
            entity.setNote(item.note());
            routeItemMapper.insert(entity);
            index++;
        }
    }

    /** 批量补齐作者名、景点数、途经城市 */
    public List<RouteVO> enrich(List<Route> routes) {
        if (routes.isEmpty()) {
            return new ArrayList<>();
        }
        List<Integer> routeIds = routes.stream().map(Route::getId).toList();

        Map<Integer, Long> countMap = new HashMap<>();
        for (Map<String, Object> row : routeItemMapper.countByRouteIds(routeIds)) {
            countMap.put(((Number) row.get("routeId")).intValue(), ((Number) row.get("spotCount")).longValue());
        }
        Map<Integer, LinkedHashSet<String>> cityMap = new HashMap<>();
        for (Map<String, Object> row : routeItemMapper.selectCityNamesByRouteIds(routeIds)) {
            cityMap.computeIfAbsent(((Number) row.get("routeId")).intValue(), k -> new LinkedHashSet<>())
                    .add((String) row.get("cityName"));
        }
        Map<Integer, String> userNames = userMapper.selectList(null).stream()
                .collect(Collectors.toMap(User::getId, u -> u.getNickname() == null ? u.getUsername() : u.getNickname(), (a, b) -> a));
        Map<Integer, String> cityNames = cityMapper.selectList(null).stream()
                .collect(Collectors.toMap(City::getId, City::getName, (a, b) -> a));

        List<RouteVO> list = new ArrayList<>(routes.size());
        for (Route r : routes) {
            RouteVO vo = new RouteVO();
            vo.setId(r.getId());
            vo.setTitle(r.getTitle());
            vo.setDays(r.getDays());
            vo.setCoverUrl(r.getCoverUrl());
            vo.setIntro(r.getIntro());
            vo.setIsOfficial(r.getIsOfficial());
            vo.setViews(r.getViews());
            vo.setCreatedAt(r.getCreatedAt());
            vo.setTags(splitCsv(r.getTags()));
            vo.setBudget(r.getBudget());
            vo.setCrowd(splitCsv(r.getCrowd()));
            vo.setCityId(r.getCityId());
            vo.setCityName(cityNames.get(r.getCityId()));
            vo.setSpotCount(countMap.getOrDefault(r.getId(), 0L).intValue());
            List<String> cities = new ArrayList<>(cityMap.getOrDefault(r.getId(), new LinkedHashSet<>()));
            vo.setCityNames(cities.size() > 3 ? cities.subList(0, 3) : cities);
            vo.setAuthorName(r.getIsOfficial() != null && r.getIsOfficial() == 1
                    ? "官方推荐"
                    : userNames.getOrDefault(r.getUserId(), "旅行者"));
            list.add(vo);
        }
        return list;
    }

    private List<String> splitCsv(String value) {
        List<String> result = new ArrayList<>();
        if (value == null || value.isBlank()) {
            return result;
        }
        for (String part : value.split(",")) {
            String item = part.trim();
            if (!item.isEmpty()) {
                result.add(item);
            }
        }
        return result;
    }
}
