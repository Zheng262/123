package com.wzut.venue.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改角色请求参数（角色编码不可修改，避免破坏权限判断）。
 */
@Data
public class RoleUpdateRequest {

    @NotBlank(message = "角色名称不能为空")
    @Size(max = 50, message = "角色名称长度不能超过 50 个字符")
    private String name;

    @Size(max = 200, message = "角色说明长度不能超过 200 个字符")
    private String description;
}
