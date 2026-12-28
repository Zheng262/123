package com.wzut.venue.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 场地返回对象，开放时间格式化为 HH:mm。
 */
@Data
@Builder
public class VenueVO {

    private Long id;
    private String code;
    private String name;
    private String category;
    private String building;
    private Integer capacity;
    private String openTime;
    private String closeTime;
    private Integer status;
    private String description;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
