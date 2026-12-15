package com.gx.tour.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gx.tour.entity.BrowseHistory;
import com.gx.tour.vo.HistoryVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface BrowseHistoryMapper extends BaseMapper<BrowseHistory> {

    /** 我的浏览足迹（按最近浏览时间倒序） */
    @Select("""
            SELECT bh.id, bh.spot_id AS spotId, bh.viewed_at AS viewedAt,
                   s.name AS spotName, s.cover_url AS coverUrl, s.level,
                   c.name AS cityName
            FROM browse_history bh
            JOIN scenic_spot s ON s.id = bh.spot_id
            LEFT JOIN city c ON c.id = s.city_id
            WHERE bh.user_id = #{userId}
            ORDER BY bh.viewed_at DESC
            LIMIT 60
            """)
    List<HistoryVO> selectByUser(@Param("userId") Integer userId);
}
