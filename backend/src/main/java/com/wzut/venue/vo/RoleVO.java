package com.wzut.venue.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 角色信息返回对象，含该角色已分配的权限 ID 列表。
 */
@Data
@Builder
public class RoleVO {

    private Long id;
    private String code;
    private String name;
    private String description;
    private List<Long> permissionIds;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
