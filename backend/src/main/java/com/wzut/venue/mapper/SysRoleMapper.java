package com.wzut.venue.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wzut.venue.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {

    /** 查询某用户拥有的全部角色 */
    @Select("SELECT r.* FROM sys_role r JOIN sys_user_role ur ON ur.role_id = r.id "
            + "WHERE ur.user_id = #{userId} ORDER BY r.id")
    List<SysRole> selectRolesByUserId(@Param("userId") Long userId);
}
