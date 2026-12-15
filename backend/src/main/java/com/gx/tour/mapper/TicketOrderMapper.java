package com.gx.tour.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gx.tour.entity.TicketOrder;
import com.gx.tour.vo.TicketOrderVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface TicketOrderMapper extends BaseMapper<TicketOrder> {

    /** 我的订单（含景点信息），status 为空时查全部 */
    @Select("""
            <script>
            SELECT o.id, o.user_id AS userId, o.spot_id AS spotId,
                   s.name AS spotName, s.cover_url AS coverUrl, s.address AS spotAddress,
                   c.name AS cityName, o.visit_date AS visitDate, o.quantity,
                   o.total_price AS totalPrice, o.contact_name AS contactName,
                   o.contact_phone AS contactPhone, o.status, o.remark, o.created_at AS createdAt
            FROM ticket_order o
            JOIN scenic_spot s ON s.id = o.spot_id
            LEFT JOIN city c ON c.id = s.city_id
            WHERE o.user_id = #{userId}
            <if test="status != null">AND o.status = #{status}</if>
            ORDER BY o.created_at DESC, o.id DESC
            </script>
            """)
    List<TicketOrderVO> selectByUser(@Param("userId") Integer userId, @Param("status") Integer status);

    /** 单条订单详情（含景点信息） */
    @Select("""
            SELECT o.id, o.user_id AS userId, o.spot_id AS spotId,
                   s.name AS spotName, s.cover_url AS coverUrl, s.address AS spotAddress,
                   c.name AS cityName, o.visit_date AS visitDate, o.quantity,
                   o.total_price AS totalPrice, o.contact_name AS contactName,
                   o.contact_phone AS contactPhone, o.status, o.remark, o.created_at AS createdAt
            FROM ticket_order o
            JOIN scenic_spot s ON s.id = o.spot_id
            LEFT JOIN city c ON c.id = s.city_id
            WHERE o.id = #{id}
            """)
    TicketOrderVO selectDetail(@Param("id") Integer id);
}
