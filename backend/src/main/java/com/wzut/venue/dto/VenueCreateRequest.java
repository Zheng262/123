package com.wzut.venue.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalTime;

/**
 * 新增场地请求参数。
 */
@Data
public class VenueCreateRequest {

    @NotBlank(message = "场地编号不能为空")
    @Pattern(regexp = "^[A-Za-z0-9-]{2,30}$", message = "场地编号需为 2-30 位字母、数字或短横线")
    private String code;

    @NotBlank(message = "场地名称不能为空")
    @Size(max = 80, message = "场地名称长度不能超过 80 个字符")
    private String name;

    @NotBlank(message = "场地类别不能为空")
    @Pattern(regexp = "^(教室|会议室|报告厅|体育场馆)$", message = "场地类别只能是 教室 / 会议室 / 报告厅 / 体育场馆")
    private String category;

    @NotBlank(message = "所在楼栋不能为空")
    @Size(max = 50, message = "所在楼栋长度不能超过 50 个字符")
    private String building;

    @NotNull(message = "容纳人数不能为空")
    @Min(value = 1, message = "容纳人数必须大于 0")
    @Max(value = 5000, message = "容纳人数不能超过 5000")
    private Integer capacity;

    @NotNull(message = "开放开始时间不能为空")
    @JsonFormat(pattern = "HH:mm")
    private LocalTime openTime;

    @NotNull(message = "开放结束时间不能为空")
    @JsonFormat(pattern = "HH:mm")
    private LocalTime closeTime;

    /** 1 可用 0 停用，不传默认 1 */
    @Min(value = 0, message = "状态只能是 0 或 1")
    @Max(value = 1, message = "状态只能是 0 或 1")
    private Integer status;

    @Size(max = 255, message = "场地说明长度不能超过 255 个字符")
    private String description;
}
