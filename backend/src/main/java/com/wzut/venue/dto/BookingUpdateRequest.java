package com.wzut.venue.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 修改预约请求参数，仅限本人且状态为"待审批"的预约单。
 */
@Data
public class BookingUpdateRequest {

    /** 不传表示不更换场地 */
    private Long venueId;

    @NotBlank(message = "预约标题不能为空")
    @Size(max = 100, message = "预约标题长度不能超过 100 个字符")
    private String title;

    @Size(max = 255, message = "用途说明长度不能超过 255 个字符")
    private String purpose;

    @NotNull(message = "开始时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;

    @NotNull(message = "结束时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;

    @NotNull(message = "使用人数不能为空")
    @Min(value = 1, message = "使用人数必须大于 0")
    @Max(value = 5000, message = "使用人数不能超过 5000")
    private Integer attendeeCount;
}
