package com.gx.tour.service;

import com.gx.tour.mapper.RankMapper;
import com.gx.tour.vo.RankVO;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 榜单中心：热门 / 收藏 / 打卡 / 口碑
 */
@Service
public class RankService {

    private final RankMapper rankMapper;

    public RankService(RankMapper rankMapper) {
        this.rankMapper = rankMapper;
    }

    public Map<String, Object> rank(String type, int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        String key = type == null || type.isBlank() ? "hot" : type.trim().toLowerCase();
        String label;
        String unit;
        List<RankVO> list;
        if ("favorite".equals(key)) {
            list = rankMapper.rankByFavorite(safeLimit);
            label = "收藏榜";
            unit = "人收藏";
        } else if ("checkin".equals(key)) {
            list = rankMapper.rankByCheckin(safeLimit);
            label = "打卡榜";
            unit = "人打卡";
        } else if ("rating".equals(key)) {
            list = rankMapper.rankByRating(safeLimit);
            label = "口碑榜";
            unit = "分好评";
        } else {
            key = "hot";
            list = rankMapper.rankByViews(safeLimit);
            label = "热门榜";
            unit = "次浏览";
        }
        for (int i = 0; i < list.size(); i++) {
            list.get(i).setRank(i + 1);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("type", key);
        result.put("label", label);
        result.put("unit", unit);
        result.put("list", list);
        return result;
    }
}
