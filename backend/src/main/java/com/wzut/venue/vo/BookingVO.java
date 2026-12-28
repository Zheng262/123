package com.wzut.venue.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 预约单返回对象，附带场地名称、申请人姓名等关联信息。
 */
@Data
@Builder
public class BookingVO {

    private Long id;
    private String bookingNo;
    private Long venueId;
    private String venueName;
    private String venueBuilding;
    private Long applicantId;
    private String applicantName;
    private String title;
    private String purpose;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;
    private Integer attendeeCount;
    private String status;
    private String statusLabel;
    private Long approverId;
    private String approverName;
    private String approveRemark;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime approvedAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
