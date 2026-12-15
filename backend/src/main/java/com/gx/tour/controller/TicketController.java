package com.gx.tour.controller;

import com.gx.tour.common.R;
import com.gx.tour.dto.Requests;
import com.gx.tour.security.UserContext;
import com.gx.tour.service.TicketService;
import com.gx.tour.vo.TicketOrderVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 门票预约与订单接口（需登录）
 */
@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    /** 提交预约订单 */
    @PostMapping
    public R<TicketOrderVO> create(@Valid @RequestBody Requests.TicketOrderSave req) {
        return R.ok(ticketService.create(UserContext.requireUserId(), req), "预约成功");
    }

    /** 我的订单 */
    @GetMapping
    public R<List<TicketOrderVO>> list(@RequestParam(required = false) Integer status) {
        return R.ok(ticketService.list(UserContext.requireUserId(), status));
    }

    /** 订单详情 */
    @GetMapping("/{id}")
    public R<TicketOrderVO> detail(@PathVariable Integer id) {
        return R.ok(ticketService.detail(UserContext.requireUserId(), id));
    }

    /** 取消订单 */
    @PostMapping("/{id}/cancel")
    public R<TicketOrderVO> cancel(@PathVariable Integer id) {
        return R.ok(ticketService.cancel(UserContext.requireUserId(), id), "订单已取消");
    }

    /** 模拟核销 */
    @PostMapping("/{id}/use")
    public R<TicketOrderVO> use(@PathVariable Integer id) {
        return R.ok(ticketService.use(UserContext.requireUserId(), id), "核销成功");
    }
}
