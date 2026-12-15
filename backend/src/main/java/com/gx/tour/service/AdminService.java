package com.gx.tour.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gx.tour.common.BusinessException;
import com.gx.tour.common.PageResult;
import com.gx.tour.dto.Requests;
import com.gx.tour.entity.Comment;
import com.gx.tour.entity.Route;
import com.gx.tour.entity.RouteItem;
import com.gx.tour.entity.ScenicSpot;
import com.gx.tour.entity.SpotTag;
import com.gx.tour.entity.User;
import com.gx.tour.mapper.CommentMapper;
import com.gx.tour.mapper.FavoriteMapper;
import com.gx.tour.mapper.RouteItemMapper;
import com.gx.tour.mapper.RouteMapper;
import com.gx.tour.mapper.ScenicSpotMapper;
import com.gx.tour.mapper.SpotTagMapper;
import com.gx.tour.mapper.UserMapper;
import com.gx.tour.vo.CommentVO;
import com.gx.tour.vo.RouteVO;
import com.gx.tour.vo.SpotCardVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 后台管理服务：景点 / 线路 / 用户 / 评论 / 统计
 */
@Service
public class AdminService {

    private final ScenicSpotMapper spotMapper;
    private final SpotTagMapper spotTagMapper;
    private final RouteMapper routeMapper;
    private final RouteItemMapper routeItemMapper;
    private final UserMapper userMapper;
    private final CommentMapper commentMapper;
    private final FavoriteMapper favoriteMapper;
    private final SpotAssembler assembler;
    private final RouteService routeService;
    private final SpotService spotService;

    public AdminService(ScenicSpotMapper spotMapper, SpotTagMapper spotTagMapper, RouteMapper routeMapper,
                        RouteItemMapper routeItemMapper, UserMapper userMapper, CommentMapper commentMapper,
                        FavoriteMapper favoriteMapper, SpotAssembler assembler,
                        RouteService routeService, SpotService spotService) {
        this.spotMapper = spotMapper;
        this.spotTagMapper = spotTagMapper;
        this.routeMapper = routeMapper;
        this.routeItemMapper = routeItemMapper;
        this.userMapper = userMapper;
        this.commentMapper = commentMapper;
        this.favoriteMapper = favoriteMapper;
        this.assembler = assembler;
        this.routeService = routeService;
        this.spotService = spotService;
    }

    // ------------------------------------------------------------ 景点管理

    public PageResult<SpotCardVO> pageSpots(String kw, Integer status, int page, int size) {
        QueryWrapper<ScenicSpot> wrapper = new QueryWrapper<>();
        if (kw != null && !kw.isBlank()) {
            wrapper.like("name", kw.trim());
        }
        if (status != null) {
            wrapper.eq("status", status);
        }
        wrapper.orderByDesc("id");
        Page<ScenicSpot> result = spotMapper.selectPage(new Page<>(page, size), wrapper);

        PageResult<SpotCardVO> vo = new PageResult<>();
        vo.setTotal(result.getTotal());
        vo.setPages(result.getPages());
        vo.setCurrent(result.getCurrent());
        vo.setSize(result.getSize());
        vo.setRecords(assembler.toCards(result.getRecords()));
        return vo;
    }

    @Transactional
    public Integer saveSpot(Requests.AdminSpotSave req) {
        ScenicSpot spot = new ScenicSpot();
        spot.setId(req.id());
        spot.setName(req.name().trim());
        spot.setCityId(req.cityId());
        spot.setCoverUrl(req.coverUrl());
        spot.setIntro(req.intro());
        spot.setBestSeason(req.bestSeason());
        spot.setSeasonTags(req.seasonTags());
        spot.setTicket(req.ticket() == null ? java.math.BigDecimal.ZERO : req.ticket());
        spot.setOpenTime(req.openTime());
        spot.setTraffic(req.traffic());
        spot.setAddress(req.address());
        spot.setLevel(req.level());
        spot.setLng(req.lng());
        spot.setLat(req.lat());
        spot.setStatus(req.status() == null ? 1 : req.status());

        if (req.id() == null) {
            spot.setViews(0);
            spot.setFavoriteCount(0);
            spotMapper.insert(spot);
        } else {
            if (spotMapper.selectById(req.id()) == null) {
                throw BusinessException.notFound("景点不存在");
            }
            spotMapper.updateById(spot);
        }
        saveSpotTags(spot.getId(), req.tagIds());
        return spot.getId();
    }

    private void saveSpotTags(Integer spotId, List<Integer> tagIds) {
        spotTagMapper.delete(new QueryWrapper<SpotTag>().eq("spot_id", spotId));
        if (tagIds == null) {
            return;
        }
        for (Integer tagId : tagIds) {
            SpotTag relation = new SpotTag();
            relation.setSpotId(spotId);
            relation.setTagId(tagId);
            spotTagMapper.insert(relation);
        }
    }

    @Transactional
    public void deleteSpot(Integer id) {
        spotMapper.deleteById(id);
        spotTagMapper.delete(new QueryWrapper<SpotTag>().eq("spot_id", id));
    }

    public void updateSpotStatus(Integer id, Integer status) {
        ScenicSpot spot = spotMapper.selectById(id);
        if (spot == null) {
            throw BusinessException.notFound("景点不存在");
        }
        spot.setStatus(status);
        spotMapper.updateById(spot);
    }

    // ------------------------------------------------------------ 线路管理

    public List<RouteVO> listRoutes() {
        return routeService.enrich(routeMapper.selectList(new QueryWrapper<Route>().orderByDesc("id")));
    }

    @Transactional
    public Integer saveRoute(Requests.AdminRouteSave req) {
        Route route = new Route();
        int days = req.days() == null || req.days() < 1 ? 1 : req.days();
        route.setTitle(req.title().trim());
        route.setDays(days);
        route.setIntro(req.intro());
        route.setTags(req.tags() == null || req.tags().isBlank() ? null : req.tags().trim());
        route.setBudget(req.budget());
        route.setCrowd(req.crowd() == null || req.crowd().isBlank() ? null : req.crowd().trim());
        route.setCityId(req.cityId());
        route.setIsOfficial(req.isOfficial() == null ? 1 : req.isOfficial());
        route.setViews(0);
        List<ScenicSpot> spots = spotMapper.selectList(new QueryWrapper<ScenicSpot>().in("id", req.spotIds()));
        route.setCoverUrl(spots.isEmpty() ? null : spots.get(0).getCoverUrl());
        routeMapper.insert(route);

        int total = req.spotIds().size();
        int index = 0;
        for (Integer spotId : req.spotIds()) {
            RouteItem item = new RouteItem();
            item.setRouteId(route.getId());
            item.setSpotId(spotId);
            item.setDayIndex(Math.min(days, 1 + (int) Math.floor(index * (double) days / total)));
            item.setSort(index);
            routeItemMapper.insert(item);
            index++;
        }
        return route.getId();
    }

    @Transactional
    public void deleteRoute(Integer id) {
        routeService.deleteByAdmin(id);
    }

    // ------------------------------------------------------------ 用户管理
    public PageResult<User> pageUsers(String kw, int page, int size) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        if (kw != null && !kw.isBlank()) {
            wrapper.like("username", kw.trim()).or().like("nickname", kw.trim());
        }
        wrapper.orderByDesc("id");
        return PageResult.of(userMapper.selectPage(new Page<>(page, size), wrapper));
    }

    public void updateUserStatus(Integer id, Integer status) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        user.setStatus(status);
        userMapper.updateById(user);
    }

    // ------------------------------------------------------------ 评论管理

    public PageResult<CommentVO> pageComments(String kw, int page, int size) {
        QueryWrapper<Comment> wrapper = new QueryWrapper<>();
        if (kw != null && !kw.isBlank()) {
            wrapper.like("content", kw.trim());
        }
        wrapper.orderByDesc("id");
        Page<Comment> result = commentMapper.selectPage(new Page<>(page, size), wrapper);

        Map<Integer, String> userNames = new HashMap<>();
        userMapper.selectList(null).forEach(u -> userNames.put(u.getId(),
                u.getNickname() == null ? u.getUsername() : u.getNickname()));
        Map<Integer, String> spotNames = new HashMap<>();
        spotMapper.selectList(null).forEach(s -> spotNames.put(s.getId(), s.getName()));

        PageResult<CommentVO> vo = new PageResult<>();
        vo.setTotal(result.getTotal());
        vo.setPages(result.getPages());
        vo.setCurrent(result.getCurrent());
        vo.setSize(result.getSize());
        vo.setRecords(result.getRecords().stream().map(c -> {
            CommentVO item = new CommentVO();
            item.setId(c.getId());
            item.setSpotId(c.getSpotId());
            item.setSpotName(spotNames.get(c.getSpotId()));
            item.setUserId(c.getUserId());
            item.setNickname(userNames.getOrDefault(c.getUserId(), "已注销用户"));
            item.setContent(c.getContent());
            item.setRating(c.getRating());
            item.setStatus(c.getStatus());
            item.setCreatedAt(c.getCreatedAt());
            return item;
        }).toList());
        return vo;
    }

    @Transactional
    public void deleteComment(Integer id) {
        commentMapper.deleteById(id);
    }

    public void updateCommentStatus(Integer id, Integer status) {
        Comment comment = commentMapper.selectById(id);
        if (comment == null) {
            throw BusinessException.notFound("评论不存在");
        }
        comment.setStatus(status);
        commentMapper.updateById(comment);
    }

    // ------------------------------------------------------------ 数据统计

    public Map<String, Object> overview() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("spotCount", spotMapper.selectCount(null));
        data.put("onlineSpotCount", spotMapper.selectCount(new QueryWrapper<ScenicSpot>().eq("status", 1)));
        data.put("userCount", userMapper.selectCount(null));
        data.put("routeCount", routeMapper.selectCount(null));
        data.put("commentCount", commentMapper.selectCount(null));
        data.put("favoriteCount", favoriteMapper.selectCount(null));

        long totalViews = spotMapper.selectList(null).stream()
                .mapToLong(s -> s.getViews() == null ? 0 : s.getViews()).sum();
        data.put("totalViews", totalViews);
        return data;
    }

    /** 排行：views 浏览量 / favorite 收藏量 */
    public List<SpotCardVO> rank(String type, int limit) {
        return spotService.hot(type, limit);
    }

    /** 各地市景点数量分布 */
    public List<Map<String, Object>> cityDistribution() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (var city : cityStats()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", city.get("name"));
            item.put("value", city.get("spotCount"));
            list.add(item);
        }
        return list;
    }

    private List<Map<String, Object>> cityStats() {
        List<Map<String, Object>> list = new ArrayList<>();
        Map<Integer, String> names = assembler.cityNameMap();
        Map<Integer, Long> counts = new HashMap<>();
        spotMapper.selectList(new QueryWrapper<ScenicSpot>().eq("status", 1))
                .forEach(s -> counts.merge(s.getCityId(), 1L, Long::sum));
        names.forEach((id, name) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", name);
            row.put("spotCount", counts.getOrDefault(id, 0L));
            list.add(row);
        });
        list.sort((a, b) -> Long.compare((Long) b.get("spotCount"), (Long) a.get("spotCount")));
        return list;
    }
}
