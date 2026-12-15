package com.gx.tour.service;

import com.gx.tour.entity.City;
import com.gx.tour.entity.Favorite;
import com.gx.tour.entity.ScenicSpot;
import com.gx.tour.mapper.CityMapper;
import com.gx.tour.mapper.FavoriteMapper;
import com.gx.tour.mapper.SpotTagMapper;
import com.gx.tour.security.UserContext;
import com.gx.tour.vo.SpotCardVO;
import com.gx.tour.vo.TagRefVO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 景点 VO 组装器：统一补充城市名、标签、收藏状态，避免各处重复查询
 */
@Component
public class SpotAssembler {

    private final CityMapper cityMapper;
    private final SpotTagMapper spotTagMapper;
    private final FavoriteMapper favoriteMapper;

    public SpotAssembler(CityMapper cityMapper, SpotTagMapper spotTagMapper, FavoriteMapper favoriteMapper) {
        this.cityMapper = cityMapper;
        this.spotTagMapper = spotTagMapper;
        this.favoriteMapper = favoriteMapper;
    }

    public List<SpotCardVO> toCards(List<ScenicSpot> spots) {
        if (spots == null || spots.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Integer, String> cityNames = cityNameMap();
        List<Integer> ids = spots.stream().map(ScenicSpot::getId).toList();
        Map<Integer, List<String>> tagMap = tagMap(ids);
        Set<Integer> favoriteIds = favoriteIds(ids);

        List<SpotCardVO> list = new ArrayList<>(spots.size());
        for (ScenicSpot s : spots) {
            SpotCardVO vo = new SpotCardVO();
            vo.setId(s.getId());
            vo.setName(s.getName());
            vo.setCityId(s.getCityId());
            vo.setCityName(cityNames.get(s.getCityId()));
            vo.setCoverUrl(s.getCoverUrl());
            vo.setLevel(s.getLevel());
            vo.setTicket(s.getTicket());
            vo.setBestSeason(s.getBestSeason());
            vo.setSeasonTags(s.getSeasonTags());
            vo.setIntro(s.getIntro());
            vo.setLng(s.getLng());
            vo.setLat(s.getLat());
            vo.setViews(s.getViews());
            vo.setFavoriteCount(s.getFavoriteCount());
            vo.setStatus(s.getStatus());
            vo.setTags(tagMap.getOrDefault(s.getId(), List.of()));
            vo.setFavorited(favoriteIds.contains(s.getId()));
            list.add(vo);
        }
        return list;
    }

    public Map<Integer, String> cityNameMap() {
        return cityMapper.selectList(null).stream()
                .collect(Collectors.toMap(City::getId, City::getName, (a, b) -> a));
    }

    public Map<Integer, List<String>> tagMap(List<Integer> spotIds) {
        Map<Integer, List<String>> map = new HashMap<>();
        if (spotIds == null || spotIds.isEmpty()) {
            return map;
        }
        for (TagRefVO ref : spotTagMapper.selectTagsBySpotIds(spotIds)) {
            map.computeIfAbsent(ref.getSpotId(), k -> new ArrayList<>()).add(ref.getTagName());
        }
        return map;
    }

    public Set<Integer> favoriteIds(List<Integer> spotIds) {
        Integer userId = UserContext.userId();
        if (userId == null || spotIds == null || spotIds.isEmpty()) {
            return new HashSet<>();
        }
        QueryWrapper<Favorite> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId).in("spot_id", spotIds);
        return favoriteMapper.selectList(wrapper).stream()
                .map(Favorite::getSpotId)
                .collect(Collectors.toSet());
    }

    public boolean isFavorited(Integer userId, Integer spotId) {
        if (userId == null) {
            return false;
        }
        QueryWrapper<Favorite> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId).eq("spot_id", spotId);
        return favoriteMapper.selectCount(wrapper) > 0;
    }
}
