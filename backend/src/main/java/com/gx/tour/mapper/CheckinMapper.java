package com.gx.tour.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gx.tour.entity.Checkin;
import com.gx.tour.vo.CheckinVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CheckinMapper extends BaseMapper<Checkin> {

    /** 我的打卡足迹（含景点信息） */
    @Select("""
            SELECT ci.id, ci.spot_id AS spotId, ci.note, ci.created_at AS createdAt,
                   s.name AS spotName, s.cover_url AS coverUrl, s.level,
                   c.name AS cityName
            FROM checkin ci
            JOIN scenic_spot s ON s.id = ci.spot_id
            LEFT JOIN city c ON c.id = s.city_id
            WHERE ci.user_id = #{userId}
            ORDER BY ci.created_at DESC
            """)
    List<CheckinVO> selectByUser(@Param("userId") Integer userId);

    /** 某景点的打卡人数 */
    @Select("SELECT COUNT(*) FROM checkin WHERE spot_id = #{spotId}")
    long countBySpot(@Param("spotId") Integer spotId);
}
