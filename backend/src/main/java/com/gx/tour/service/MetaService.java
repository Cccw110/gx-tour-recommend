package com.gx.tour.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.gx.tour.entity.City;
import com.gx.tour.entity.ThemeTag;
import com.gx.tour.mapper.CityMapper;
import com.gx.tour.mapper.ThemeTagMapper;
import com.gx.tour.vo.CityVO;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 基础元数据服务：地市、主题标签
 */
@Service
public class MetaService {

    private final CityMapper cityMapper;
    private final ThemeTagMapper themeTagMapper;

    public MetaService(CityMapper cityMapper, ThemeTagMapper themeTagMapper) {
        this.cityMapper = cityMapper;
        this.themeTagMapper = themeTagMapper;
    }

    public List<CityVO> cities() {
        return cityMapper.listWithSpotCount();
    }

    public List<ThemeTag> tags() {
        return themeTagMapper.selectList(new QueryWrapper<ThemeTag>().orderByAsc("sort", "id"));
    }

    public City byMapKey(String mapPathKey) {
        return cityMapper.selectOne(new QueryWrapper<City>().eq("map_path_key", mapPathKey).last("LIMIT 1"));
    }
}
