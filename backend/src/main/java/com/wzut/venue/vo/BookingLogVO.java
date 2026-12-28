package com.wzut.venue.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 预约流转日志返回对象。
 */
@Data
@Builder
public class BookingLogVO {

    private Long id;
    private Long bookingId;
    private String action;
    private String actionLabel;
    private String operatorId;
    private String operatorName;
    private String fromStatus;
    private String fromStatusLabel;
    private String toStatus;
    private String toStatusLabel;
    private String remark;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
