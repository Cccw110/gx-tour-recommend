package com.gx.tour.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gx.tour.entity.City;
import com.gx.tour.vo.CityVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CityMapper extends BaseMapper<City> {

    /** 地市列表 + 上架景点数量 */
    @Select("""
            SELECT c.*, (SELECT COUNT(*) FROM scenic_spot s WHERE s.city_id = c.id AND s.status = 1) AS spot_count
            FROM city c
            ORDER BY c.sort, c.id
            """)
    List<CityVO> listWithSpotCount();
}
