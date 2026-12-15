package com.gx.tour.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gx.tour.entity.RouteItem;
import com.gx.tour.vo.RouteItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface RouteItemMapper extends BaseMapper<RouteItem> {

    /** 线路明细（关联景点与城市信息） */
    @Select("""
            SELECT ri.id, ri.route_id AS routeId, ri.spot_id AS spotId, ri.day_index AS dayIndex, ri.sort, ri.note,
                   s.name AS spotName, s.cover_url AS spotCover, s.level AS spotLevel, s.lng, s.lat,
                   c.name AS cityName
            FROM route_item ri
            JOIN scenic_spot s ON s.id = ri.spot_id
            LEFT JOIN city c ON c.id = s.city_id
            WHERE ri.route_id = #{routeId}
            ORDER BY ri.day_index, ri.sort, ri.id
            """)
    List<RouteItemVO> selectDetailByRouteId(@Param("routeId") Integer routeId);

    /** 批量统计各线路的途经城市名称 */
    @Select("""
            <script>
            SELECT ri.route_id AS routeId, c.name AS cityName
            FROM route_item ri
            JOIN scenic_spot s ON s.id = ri.spot_id
            JOIN city c ON c.id = s.city_id
            WHERE ri.route_id IN
            <foreach collection="routeIds" item="id" open="(" separator="," close=")">#{id}</foreach>
            GROUP BY ri.route_id, c.name
            </script>
            """)
    List<java.util.Map<String, Object>> selectCityNamesByRouteIds(@Param("routeIds") java.util.Collection<Integer> routeIds);

    /** 批量统计各线路景点数 */
    @Select("""
            <script>
            SELECT route_id AS routeId, COUNT(*) AS spotCount
            FROM route_item
            WHERE route_id IN
            <foreach collection="routeIds" item="id" open="(" separator="," close=")">#{id}</foreach>
            GROUP BY route_id
            </script>
            """)
    List<java.util.Map<String, Object>> countByRouteIds(@Param("routeIds") java.util.Collection<Integer> routeIds);
}
