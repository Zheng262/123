package com.wzut.venue.security;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 认证通过后放入 SecurityContext 的当前登录用户信息。
 * permissions 为该用户所有角色权限的并集，每次请求都从数据库实时查询，
 * 因此管理员修改角色权限后无需重新登录即可生效。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginUser {

    private Long userId;
    private String username;
    private String nickname;
    /** 角色编码，如 ADMIN / APPROVER / USER */
    private List<String> roleCodes;
    /** 权限标识，如 booking:approve */
    private List<String> permissions;

    public boolean hasRole(String roleCode) {
        return roleCodes != null && roleCodes.contains(roleCode);
    }
}
