package com.gx.tour.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 门票订单（含景点信息） */
@Data
public class TicketOrderVO {

    private Integer id;
    private Integer userId;
    private Integer spotId;
    private String spotName;
    private String coverUrl;
    private String spotAddress;
    private String cityName;
    private LocalDate visitDate;
    private Integer quantity;
    private BigDecimal totalPrice;
    private String contactName;
    private String contactPhone;
    private Integer status;
    private String statusText;
    private String remark;
    private LocalDateTime createdAt;
}
