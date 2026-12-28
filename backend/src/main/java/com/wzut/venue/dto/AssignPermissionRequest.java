package com.wzut.venue.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 给角色分配权限请求参数（整体覆盖；传空列表表示清空该角色的全部权限）。
 */
@Data
public class AssignPermissionRequest {

    @NotNull(message = "权限 ID 列表不能为空")
    private List<Long> permissionIds;
}
