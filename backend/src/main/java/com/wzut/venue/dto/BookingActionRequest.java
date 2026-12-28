package com.wzut.venue.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 审批 / 驳回 / 取消 / 核销时的备注参数，可以只传 { "remark": "..." }。
 */
@Data
public class BookingActionRequest {

    @Size(max = 255, message = "备注长度不能超过 255 个字符")
    private String remark;
}
