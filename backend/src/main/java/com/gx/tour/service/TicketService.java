package com.gx.tour.service;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.gx.tour.common.BusinessException;
import com.gx.tour.dto.Requests;
import com.gx.tour.entity.ScenicSpot;
import com.gx.tour.entity.TicketOrder;
import com.gx.tour.mapper.ScenicSpotMapper;
import com.gx.tour.mapper.TicketOrderMapper;
import com.gx.tour.vo.TicketOrderVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 门票预约与订单服务
 */
@Service
public class TicketService {

    private static final Pattern PHONE = Pattern.compile("^1\\d{10}$");

    private final TicketOrderMapper orderMapper;
    private final ScenicSpotMapper spotMapper;

    public TicketService(TicketOrderMapper orderMapper, ScenicSpotMapper spotMapper) {
        this.orderMapper = orderMapper;
        this.spotMapper = spotMapper;
    }

    /** 下单 */
    @Transactional
    public TicketOrderVO create(Integer userId, Requests.TicketOrderSave req) {
        ScenicSpot spot = spotMapper.selectById(req.spotId());
        if (spot == null || spot.getStatus() == null || spot.getStatus() != 1) {
            throw BusinessException.notFound("景点不存在或已下架");
        }
        int quantity = req.quantity() == null ? 1 : req.quantity();
        if (quantity < 1 || quantity > 9) {
            throw new BusinessException("购票数量需在 1-9 张之间");
        }
        LocalDate visitDate = req.visitDate();
        LocalDate today = LocalDate.now();
        if (visitDate == null) {
            throw new BusinessException("请选择游玩日期");
        }
        if (visitDate.isBefore(today)) {
            throw new BusinessException("游玩日期不能早于今天");
        }
        if (visitDate.isAfter(today.plusDays(90))) {
            throw new BusinessException("最多可预约未来 90 天内的日期");
        }
        String contactName = req.contactName() == null ? "" : req.contactName().trim();
        if (contactName.isEmpty()) {
            throw new BusinessException("请填写联系人");
        }
        String phone = req.contactPhone() == null ? "" : req.contactPhone().trim();
        if (!PHONE.matcher(phone).matches()) {
            throw new BusinessException("请填写正确的 11 位手机号");
        }

        BigDecimal price = spot.getTicket() == null ? BigDecimal.ZERO : spot.getTicket();
        TicketOrder order = new TicketOrder();
        order.setUserId(userId);
        order.setSpotId(spot.getId());
        order.setVisitDate(visitDate);
        order.setQuantity(quantity);
        order.setTotalPrice(price.multiply(BigDecimal.valueOf(quantity)));
        order.setContactName(contactName);
        order.setContactPhone(phone);
        order.setStatus(0);
        order.setRemark(req.remark() == null || req.remark().isBlank() ? null : req.remark().trim());
        orderMapper.insert(order);
        return detail(userId, order.getId());
    }

    /** 我的订单 */
    public List<TicketOrderVO> list(Integer userId, Integer status) {
        List<TicketOrderVO> list = orderMapper.selectByUser(userId, status);
        list.forEach(vo -> vo.setStatusText(statusText(vo.getStatus())));
        return list;
    }

    /** 订单详情（校验归属） */
    public TicketOrderVO detail(Integer userId, Integer id) {
        TicketOrderVO vo = orderMapper.selectDetail(id);
        if (vo == null) {
            throw BusinessException.notFound("订单不存在");
        }
        if (!userId.equals(vo.getUserId())) {
            throw BusinessException.forbidden("无权查看该订单");
        }
        vo.setStatusText(statusText(vo.getStatus()));
        return vo;
    }

    /** 取消订单：仅待使用可取消 */
    @Transactional
    public TicketOrderVO cancel(Integer userId, Integer id) {
        TicketOrder order = requireOwned(userId, id);
        if (order.getStatus() == null || order.getStatus() != 0) {
            throw new BusinessException("当前订单状态不可取消");
        }
        orderMapper.update(null, new UpdateWrapper<TicketOrder>().eq("id", id).set("status", 2));
        return detail(userId, id);
    }

    /** 模拟核销：待使用 -> 已使用 */
    @Transactional
    public TicketOrderVO use(Integer userId, Integer id) {
        TicketOrder order = requireOwned(userId, id);
        if (order.getStatus() == null || order.getStatus() != 0) {
            throw new BusinessException("当前订单状态不可核销");
        }
        orderMapper.update(null, new UpdateWrapper<TicketOrder>().eq("id", id).set("status", 1));
        return detail(userId, id);
    }

    private TicketOrder requireOwned(Integer userId, Integer id) {
        TicketOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw BusinessException.notFound("订单不存在");
        }
        if (!userId.equals(order.getUserId())) {
            throw BusinessException.forbidden("无权操作该订单");
        }
        return order;
    }

    private static String statusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "待使用";
            case 1 -> "已使用";
            case 2 -> "已取消";
            default -> "未知";
        };
    }
}
