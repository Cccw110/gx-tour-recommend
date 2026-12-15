package com.gx.tour.mapper;

import com.gx.tour.vo.RankVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/** 榜单聚合查询 */
@Mapper
public interface RankMapper {

    /** 热门榜：浏览量 */
    @Select("""
            SELECT s.id AS spotId, s.name, s.cover_url AS coverUrl, c.name AS cityName,
                   s.level, s.ticket, s.views, s.favorite_count AS favoriteCount,
                   CAST(s.views AS DECIMAL(12,1)) AS metricValue
            FROM scenic_spot s
            LEFT JOIN city c ON c.id = s.city_id
            WHERE s.status = 1
            ORDER BY s.views DESC
            LIMIT #{limit}
            """)
    List<RankVO> rankByViews(@Param("limit") int limit);

    /** 收藏榜 */
    @Select("""
            SELECT s.id AS spotId, s.name, s.cover_url AS coverUrl, c.name AS cityName,
                   s.level, s.ticket, s.views, s.favorite_count AS favoriteCount,
                   CAST(s.favorite_count AS DECIMAL(12,1)) AS metricValue
            FROM scenic_spot s
            LEFT JOIN city c ON c.id = s.city_id
            WHERE s.status = 1
            ORDER BY s.favorite_count DESC, s.views DESC
            LIMIT #{limit}
            """)
    List<RankVO> rankByFavorite(@Param("limit") int limit);

    /** 打卡榜 */
    @Select("""
            SELECT s.id AS spotId, s.name, s.cover_url AS coverUrl, c.name AS cityName,
                   s.level, s.ticket, s.views, s.favorite_count AS favoriteCount,
                   IFNULL(t.cnt, 0) AS checkinCount,
                   CAST(IFNULL(t.cnt, 0) AS DECIMAL(12,1)) AS metricValue
            FROM scenic_spot s
            LEFT JOIN city c ON c.id = s.city_id
            LEFT JOIN (SELECT spot_id, COUNT(*) cnt FROM checkin GROUP BY spot_id) t ON t.spot_id = s.id
            WHERE s.status = 1
            ORDER BY IFNULL(t.cnt, 0) DESC, s.views DESC
            LIMIT #{limit}
            """)
    List<RankVO> rankByCheckin(@Param("limit") int limit);

    /** 口碑榜：评论平均分 */
    @Select("""
            SELECT s.id AS spotId, s.name, s.cover_url AS coverUrl, c.name AS cityName,
                   s.level, s.ticket, s.views, s.favorite_count AS favoriteCount,
                   ROUND(IFNULL(t.avg_rating, 0), 1) AS rating,
                   IFNULL(t.cnt, 0) AS commentCount,
                   ROUND(IFNULL(t.avg_rating, 0), 1) AS metricValue
            FROM scenic_spot s
            LEFT JOIN city c ON c.id = s.city_id
            LEFT JOIN (SELECT spot_id, AVG(rating) avg_rating, COUNT(*) cnt
                       FROM comment WHERE status = 1 GROUP BY spot_id) t ON t.spot_id = s.id
            WHERE s.status = 1
            ORDER BY IFNULL(t.avg_rating, 0) DESC, IFNULL(t.cnt, 0) DESC, s.views DESC
            LIMIT #{limit}
            """)
    List<RankVO> rankByRating(@Param("limit") int limit);
}
