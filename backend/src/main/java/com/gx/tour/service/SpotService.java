package com.gx.tour.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gx.tour.common.BusinessException;
import com.gx.tour.common.PageResult;
import com.gx.tour.entity.City;
import com.gx.tour.entity.Checkin;
import com.gx.tour.entity.ScenicSpot;
import com.gx.tour.entity.SpotImage;
import com.gx.tour.entity.SpotTag;
import com.gx.tour.mapper.CheckinMapper;
import com.gx.tour.mapper.CityMapper;
import com.gx.tour.mapper.CommentMapper;
import com.gx.tour.mapper.ScenicSpotMapper;
import com.gx.tour.mapper.SpotImageMapper;
import com.gx.tour.mapper.SpotTagMapper;
import com.gx.tour.security.UserContext;
import com.gx.tour.vo.SpotCardVO;
import com.gx.tour.vo.SpotDetailVO;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 景点核心服务：列表筛选、详情、热门排行、季节选项
 */
@Service
public class SpotService {

    private static final List<String> SEASONS = List.of("春", "夏", "秋", "冬");

    private final ScenicSpotMapper spotMapper;
    private final SpotImageMapper imageMapper;
    private final SpotTagMapper spotTagMapper;
    private final CityMapper cityMapper;
    private final CommentMapper commentMapper;
    private final CheckinMapper checkinMapper;
    private final SpotAssembler assembler;

    public SpotService(ScenicSpotMapper spotMapper, SpotImageMapper imageMapper, SpotTagMapper spotTagMapper,
                       CityMapper cityMapper, CommentMapper commentMapper, CheckinMapper checkinMapper,
                       SpotAssembler assembler) {
        this.spotMapper = spotMapper;
        this.imageMapper = imageMapper;
        this.spotTagMapper = spotTagMapper;
        this.cityMapper = cityMapper;
        this.commentMapper = commentMapper;
        this.checkinMapper = checkinMapper;
        this.assembler = assembler;
    }

    /**
     * 景点分页查询（仅上架景点）
     *
     * @param cityKey 地市 map_path_key，首页点地图时使用
     */
    public PageResult<SpotCardVO> page(Integer cityId, String cityKey, Integer tagId, String season,
                                       String kw, String sort, int page, int size) {
        QueryWrapper<ScenicSpot> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1);

        if (cityId != null) {
            wrapper.eq("city_id", cityId);
        } else if (cityKey != null && !cityKey.isBlank()) {
            City city = cityMapper.selectOne(new QueryWrapper<City>().eq("map_path_key", cityKey).last("LIMIT 1"));
            if (city == null) {
                return PageResult.empty(page, size);
            }
            wrapper.eq("city_id", city.getId());
        }

        if (tagId != null) {
            List<Integer> spotIds = spotTagMapper.selectList(new QueryWrapper<SpotTag>().eq("tag_id", tagId))
                    .stream().map(SpotTag::getSpotId).toList();
            if (spotIds.isEmpty()) {
                return PageResult.empty(page, size);
            }
            wrapper.in("id", spotIds);
        }

        if (season != null && !season.isBlank()) {
            wrapper.like("season_tags", season);
        }

        if (kw != null && !kw.isBlank()) {
            String keyword = kw.trim();
            wrapper.and(w -> w.like("name", keyword).or().like("intro", keyword).or().like("address", keyword));
        }

        switch (sort == null ? "hot" : sort) {
            case "favorite" -> wrapper.orderByDesc("favorite_count");
            case "new" -> wrapper.orderByDesc("id");
            case "ticketAsc" -> wrapper.orderByAsc("ticket");
            case "ticketDesc" -> wrapper.orderByDesc("ticket");
            default -> wrapper.orderByDesc("views");
        }

        Page<ScenicSpot> result = spotMapper.selectPage(new Page<>(page, size), wrapper);
        PageResult<SpotCardVO> vo = new PageResult<>();
        vo.setTotal(result.getTotal());
        vo.setPages(result.getPages());
        vo.setCurrent(result.getCurrent());
        vo.setSize(result.getSize());
        vo.setRecords(assembler.toCards(result.getRecords()));
        return vo;
    }

    /** 景点详情，并累计浏览量 */
    public SpotDetailVO detail(Integer id) {
        ScenicSpot spot = spotMapper.selectById(id);
        if (spot == null || spot.getStatus() == null || spot.getStatus() != 1) {
            throw BusinessException.notFound("景点不存在或已下架");
        }
        spotMapper.update(null, new UpdateWrapper<ScenicSpot>()
                .eq("id", id).setSql("views = views + 1"));
        spot.setViews(spot.getViews() == null ? 1 : spot.getViews() + 1);

        SpotDetailVO vo = new SpotDetailVO();
        vo.setId(spot.getId());
        vo.setName(spot.getName());
        vo.setCityId(spot.getCityId());
        vo.setCityName(assembler.cityNameMap().get(spot.getCityId()));
        vo.setCoverUrl(spot.getCoverUrl());
        vo.setIntro(spot.getIntro());
        vo.setBestSeason(spot.getBestSeason());
        vo.setSeasonTags(spot.getSeasonTags());
        vo.setTicket(spot.getTicket());
        vo.setOpenTime(spot.getOpenTime());
        vo.setTraffic(spot.getTraffic());
        vo.setAddress(spot.getAddress());
        vo.setLevel(spot.getLevel());
        vo.setLng(spot.getLng());
        vo.setLat(spot.getLat());
        vo.setViews(spot.getViews());
        vo.setFavoriteCount(spot.getFavoriteCount());

        List<String> images = new ArrayList<>();
        if (spot.getCoverUrl() != null) {
            images.add(spot.getCoverUrl());
        }
        imageMapper.selectList(new QueryWrapper<SpotImage>().eq("spot_id", id).orderByAsc("sort"))
                .forEach(img -> {
                    if (!images.contains(img.getUrl())) {
                        images.add(img.getUrl());
                    }
                });
        vo.setImages(images);
        vo.setTags(assembler.tagMap(List.of(id)).getOrDefault(id, List.of()));
        Integer userId = UserContext.userId();
        vo.setFavorited(assembler.isFavorited(userId, id));
        vo.setCheckedIn(userId != null && checkinMapper.selectCount(new QueryWrapper<Checkin>()
                .eq("user_id", userId).eq("spot_id", id)) > 0);
        vo.setCheckinCount((int) checkinMapper.countBySpot(id));
        vo.setComments(commentMapper.selectBySpotId(id, userId));

        // 同城推荐
        List<ScenicSpot> nearby = spotMapper.selectList(new QueryWrapper<ScenicSpot>()
                .eq("status", 1).eq("city_id", spot.getCityId()).ne("id", id)
                .orderByDesc("views").last("LIMIT 4"));
        vo.setNearby(assembler.toCards(nearby));
        return vo;
    }

    /** 热门排行：views（浏览量）/ favorite（收藏量） */
    public List<SpotCardVO> hot(String type, int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        QueryWrapper<ScenicSpot> wrapper = new QueryWrapper<ScenicSpot>().eq("status", 1);
        if ("favorite".equalsIgnoreCase(type)) {
            wrapper.orderByDesc("favorite_count");
        } else {
            wrapper.orderByDesc("views");
        }
        wrapper.last("LIMIT " + safeLimit);
        return assembler.toCards(spotMapper.selectList(wrapper));
    }

    /** 附近景点：按球面距离升序返回 */
    public List<SpotCardVO> nearby(double lng, double lat, double radiusKm, int limit) {
        double radius = Math.min(Math.max(radiusKm, 1), 2000);
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        List<ScenicSpot> spots = spotMapper.selectList(new QueryWrapper<ScenicSpot>()
                .eq("status", 1).isNotNull("lng").isNotNull("lat"));
        List<SpotCardVO> cards = assembler.toCards(spots);
        for (SpotCardVO card : cards) {
            if (card.getLng() != null && card.getLat() != null) {
                double d = distanceKm(lat, lng, card.getLat().doubleValue(), card.getLng().doubleValue());
                card.setDistance(Math.round(d * 10.0) / 10.0);
            }
        }
        return cards.stream()
                .filter(c -> c.getDistance() != null && c.getDistance() <= radius)
                .sorted(Comparator.comparingDouble(SpotCardVO::getDistance))
                .limit(safeLimit)
                .toList();
    }

    /** Haversine 球面距离（km） */
    private static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 6371.0 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    /** 季节选项（含数量），用于筛选栏 */
    public List<Map<String, Object>> seasonOptions() {
        List<Map<String, Object>> options = new ArrayList<>();
        for (String season : SEASONS) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("value", season);
            item.put("label", season + "季");
            item.put("count", spotMapper.selectCount(new QueryWrapper<ScenicSpot>()
                    .eq("status", 1).like("season_tags", season)));
            options.add(item);
        }
        return options;
    }
}
