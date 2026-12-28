package com.wzut.venue.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 权限实体（sys_permission），一条记录对应一个接口级操作权限。
 */
@Data
@TableName("sys_permission")
public class SysPermission {

    @TableId(type = IdType.AUTO)
    private Long id;
    /** 权限标识，如 booking:approve */
    private String code;
    private String name;
    /** 所属模块：系统管理 / 场地管理 / 预约管理 */
    private String module;
    private String description;
    private LocalDateTime createdAt;
}
