package com.gx.tour.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 门票订单 */
@Data
@TableName("ticket_order")
public class TicketOrder {

    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer userId;
    private Integer spotId;
    private LocalDate visitDate;
    private Integer quantity;
    private BigDecimal totalPrice;
    private String contactName;
    private String contactPhone;
    /** 0 待使用 / 1 已使用 / 2 已取消 */
    private Integer status;
    private String remark;
    private LocalDateTime createdAt;
}
