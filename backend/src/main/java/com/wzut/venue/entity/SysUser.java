package com.wzut.venue.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体（sys_user），仅用于持久层，不直接返回给前端。
 */
@Data
@TableName("sys_user")
public class SysUser {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    /** BCrypt 哈希后的密码，任何接口都不返回该字段 */
    @JsonIgnore
    private String password;
    private String nickname;
    private String email;
    private String phone;
    /** 1 正常 0 禁用 */
    private Integer status;
    /** 令牌版本号，退出登录时 +1，使旧 JWT 失效 */
    private Integer tokenVersion;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
