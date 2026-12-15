package com.gx.tour.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.gx.tour.common.BusinessException;
import com.gx.tour.entity.Checkin;
import com.gx.tour.entity.ScenicSpot;
import com.gx.tour.mapper.CheckinMapper;
import com.gx.tour.mapper.ScenicSpotMapper;
import com.gx.tour.vo.CheckinVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 打卡服务
 */
@Service
public class CheckinService {

    private final CheckinMapper checkinMapper;
    private final ScenicSpotMapper spotMapper;

    public CheckinService(CheckinMapper checkinMapper, ScenicSpotMapper spotMapper) {
        this.checkinMapper = checkinMapper;
        this.spotMapper = spotMapper;
    }

    public List<CheckinVO> listByUser(Integer userId) {
        return checkinMapper.selectByUser(userId);
    }

    public boolean isCheckedIn(Integer userId, Integer spotId) {
        return userId != null && checkinMapper.selectCount(new QueryWrapper<Checkin>()
                .eq("user_id", userId).eq("spot_id", spotId)) > 0;
    }

    public long countBySpot(Integer spotId) {
        return checkinMapper.countBySpot(spotId);
    }

    /** 打卡（重复打卡时仅更新随笔），返回打卡后是否已打卡 */
    @Transactional
    public boolean checkin(Integer userId, Integer spotId, String note) {
        ScenicSpot spot = spotMapper.selectById(spotId);
        if (spot == null) {
            throw BusinessException.notFound("景点不存在");
        }
        Checkin exists = checkinMapper.selectOne(new QueryWrapper<Checkin>()
                .eq("user_id", userId).eq("spot_id", spotId).last("LIMIT 1"));
        if (exists != null) {
            if (note != null && !note.isBlank()) {
                exists.setNote(note.trim());
                checkinMapper.updateById(exists);
            }
            return true;
        }
        Checkin checkin = new Checkin();
        checkin.setUserId(userId);
        checkin.setSpotId(spotId);
        checkin.setNote(note == null || note.isBlank() ? null : note.trim());
        checkinMapper.insert(checkin);
        return true;
    }

    @Transactional
    public void cancel(Integer userId, Integer spotId) {
        checkinMapper.delete(new QueryWrapper<Checkin>().eq("user_id", userId).eq("spot_id", spotId));
    }
}
