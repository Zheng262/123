package com.wzut.venue.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增角色请求参数。
 */
@Data
public class RoleCreateRequest {

    @NotBlank(message = "角色编码不能为空")
    @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,29}$", message = "角色编码需为 2-30 位大写字母、数字或下划线，且以字母开头")
    private String code;

    @NotBlank(message = "角色名称不能为空")
    @Size(max = 50, message = "角色名称长度不能超过 50 个字符")
    private String name;

    @Size(max = 200, message = "角色说明长度不能超过 200 个字符")
    private String description;
}
