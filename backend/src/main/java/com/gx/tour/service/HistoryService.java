package com.gx.tour.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.gx.tour.entity.BrowseHistory;
import com.gx.tour.mapper.BrowseHistoryMapper;
import com.gx.tour.mapper.ScenicSpotMapper;
import com.gx.tour.vo.HistoryVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 浏览足迹服务
 */
@Service
public class HistoryService {

    private final BrowseHistoryMapper historyMapper;
    private final ScenicSpotMapper spotMapper;

    public HistoryService(BrowseHistoryMapper historyMapper, ScenicSpotMapper spotMapper) {
        this.historyMapper = historyMapper;
        this.spotMapper = spotMapper;
    }

    public List<HistoryVO> listByUser(Integer userId) {
        return historyMapper.selectByUser(userId);
    }

    /** 记录一次浏览（同一景点仅保留最近一条） */
    @Transactional
    public void record(Integer userId, Integer spotId) {
        if (spotMapper.selectById(spotId) == null) {
            return;
        }
        BrowseHistory exists = historyMapper.selectOne(new QueryWrapper<BrowseHistory>()
                .eq("user_id", userId).eq("spot_id", spotId).last("LIMIT 1"));
        if (exists != null) {
            exists.setViewedAt(LocalDateTime.now());
            historyMapper.updateById(exists);
            return;
        }
        BrowseHistory history = new BrowseHistory();
        history.setUserId(userId);
        history.setSpotId(spotId);
        history.setViewedAt(LocalDateTime.now());
        historyMapper.insert(history);
    }

    @Transactional
    public void clear(Integer userId) {
        historyMapper.delete(new QueryWrapper<BrowseHistory>().eq("user_id", userId));
    }

    @Transactional
    public void remove(Integer userId, Integer spotId) {
        historyMapper.delete(new QueryWrapper<BrowseHistory>()
                .eq("user_id", userId).eq("spot_id", spotId));
    }
}
