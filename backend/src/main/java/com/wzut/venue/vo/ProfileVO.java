package com.wzut.venue.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 当前登录用户的角色与权限信息，供前端渲染菜单、按钮使用。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProfileVO {

    private Long id;
    private String username;
    private String nickname;
    private String email;
    private String phone;
    private List<String> roles;
    private List<String> permissions;
}
