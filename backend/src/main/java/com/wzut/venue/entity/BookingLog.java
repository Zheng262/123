package com.wzut.venue.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 预约流转日志实体（booking_log），每次状态变化记录一条。
 */
@Data
@TableName("booking_log")
public class BookingLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long bookingId;
    private Long operatorId;
    private String operatorName;
    /** SUBMIT / UPDATE / APPROVE / REJECT / CANCEL / COMPLETE */
    private String action;
    private String fromStatus;
    private String toStatus;
    private String remark;
    private LocalDateTime createdAt;
}
