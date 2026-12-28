package com.wzut.venue.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wzut.venue.entity.SysPermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysPermissionMapper extends BaseMapper<SysPermission> {

    /**
     * 查询某个用户最终拥有的全部权限标识（用户 -> 角色 -> 权限，去重）。
     * 每次请求实时查询，保证权限变更即时生效。
     */
    @Select("SELECT DISTINCT p.code FROM sys_permission p "
            + "JOIN sys_role_permission rp ON rp.permission_id = p.id "
            + "JOIN sys_user_role ur ON ur.role_id = rp.role_id "
            + "WHERE ur.user_id = #{userId} ORDER BY p.code")
    List<String> selectPermCodesByUserId(@Param("userId") Long userId);
}
