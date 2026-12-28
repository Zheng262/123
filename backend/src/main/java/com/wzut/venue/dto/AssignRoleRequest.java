package com.wzut.venue.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 给用户分配角色请求参数（整体覆盖）。
 */
@Data
public class AssignRoleRequest {

    @NotEmpty(message = "至少需要分配一个角色")
    private List<Long> roleIds;
}
