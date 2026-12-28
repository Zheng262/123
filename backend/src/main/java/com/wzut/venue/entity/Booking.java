package com.wzut.venue.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 预约单实体（booking）。状态流转见 {@link com.wzut.venue.entity.BookingStatus}。
 */
@Data
@TableName("booking")
public class Booking {

    @TableId(type = IdType.AUTO)
    private Long id;
    /** 预约单号，唯一 */
    private String bookingNo;
    private Long venueId;
    private Long applicantId;
    private String title;
    private String purpose;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer attendeeCount;
    /** PENDING / APPROVED / REJECTED / CANCELLED / COMPLETED */
    private String status;
    private Long approverId;
    private String approveRemark;
    private LocalDateTime approvedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
