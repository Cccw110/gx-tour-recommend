package com.gx.tour.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gx.tour.common.BusinessException;
import com.gx.tour.common.PageResult;
import com.gx.tour.entity.City;
import com.gx.tour.entity.Notice;
import com.gx.tour.entity.ScenicSpot;
import com.gx.tour.mapper.CityMapper;
import com.gx.tour.mapper.NoticeMapper;
import com.gx.tour.mapper.ScenicSpotMapper;
import com.gx.tour.vo.NoticeVO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 景区公告服务
 */
@Service
public class NoticeService {

    private final NoticeMapper noticeMapper;
    private final ScenicSpotMapper spotMapper;
    private final CityMapper cityMapper;

    public NoticeService(NoticeMapper noticeMapper, ScenicSpotMapper spotMapper, CityMapper cityMapper) {
        this.noticeMapper = noticeMapper;
        this.spotMapper = spotMapper;
        this.cityMapper = cityMapper;
    }

    /** 公告分页 */
    public PageResult<NoticeVO> page(String type, Integer cityId, Integer spotId, int page, int size) {
        QueryWrapper<Notice> wrapper = baseWrapper();
        if (type != null && !type.isBlank()) {
            wrapper.eq("type", type.trim());
        }
        if (cityId != null) {
            wrapper.eq("city_id", cityId);
        }
        if (spotId != null) {
            wrapper.eq("spot_id", spotId);
        }
        wrapper.orderByDesc("level").orderByDesc("publish_at");
        Page<Notice> result = noticeMapper.selectPage(new Page<>(page, size), wrapper);
        Map<Integer, String> spots = spotNames();
        Map<Integer, String> cities = cityNames();
        return PageResult.of(result, notice -> toVO(notice, spots, cities));
    }

    /** 最新公告（首页公告条） */
    public List<NoticeVO> latest(int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 10);
        QueryWrapper<Notice> wrapper = baseWrapper().orderByDesc("level").orderByDesc("publish_at");
        wrapper.last("LIMIT " + safeLimit);
        List<Notice> list = noticeMapper.selectList(wrapper);
        return toVOs(list);
    }

    /** 公告详情 */
    public NoticeVO detail(Integer id) {
        Notice notice = noticeMapper.selectById(id);
        if (notice == null || notice.getStatus() == null || notice.getStatus() != 1) {
            throw BusinessException.notFound("公告不存在或已下架");
        }
        return toVO(notice, spotNames(), cityNames());
    }

    private QueryWrapper<Notice> baseWrapper() {
        return new QueryWrapper<Notice>()
                .eq("status", 1)
                .le("publish_at", LocalDateTime.now());
    }

    private List<NoticeVO> toVOs(List<Notice> list) {
        Map<Integer, String> spots = spotNames();
        Map<Integer, String> cities = cityNames();
        return list.stream().map(n -> toVO(n, spots, cities)).toList();
    }

    private NoticeVO toVO(Notice notice, Map<Integer, String> spots, Map<Integer, String> cities) {
        NoticeVO vo = new NoticeVO();
        vo.setId(notice.getId());
        vo.setTitle(notice.getTitle());
        vo.setContent(notice.getContent());
        vo.setType(notice.getType());
        vo.setTypeText(typeText(notice.getType()));
        vo.setLevel(notice.getLevel());
        vo.setSpotId(notice.getSpotId());
        vo.setSpotName(notice.getSpotId() == null ? null : spots.get(notice.getSpotId()));
        vo.setCityId(notice.getCityId());
        vo.setCityName(notice.getCityId() == null ? null : cities.get(notice.getCityId()));
        vo.setPublishAt(notice.getPublishAt());
        return vo;
    }

    private Map<Integer, String> spotNames() {
        return spotMapper.selectList(null).stream()
                .collect(Collectors.toMap(ScenicSpot::getId, ScenicSpot::getName, (a, b) -> a));
    }

    private Map<Integer, String> cityNames() {
        return cityMapper.selectList(null).stream()
                .collect(Collectors.toMap(City::getId, City::getName, (a, b) -> a));
    }

    private static String typeText(String type) {
        if (type == null) {
            return "公告";
        }
        return switch (type) {
            case "activity" -> "活动";
            case "traffic" -> "交通";
            default -> "公告";
        };
    }
}
