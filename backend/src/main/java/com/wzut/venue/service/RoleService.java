package com.wzut.venue.service;

import com.wzut.venue.dto.RoleCreateRequest;
import com.wzut.venue.dto.RoleUpdateRequest;
import com.wzut.venue.entity.SysRole;
import com.wzut.venue.vo.RoleVO;

import java.util.List;

/**
 * 角色管理服务（RBAC 的一部分）。
 */
public interface RoleService {

    List<RoleVO> list();

    RoleVO getById(Long id);

    RoleVO create(RoleCreateRequest request);

    RoleVO update(Long id, RoleUpdateRequest request);

    void delete(Long id);

    RoleVO assignPermissions(Long id, List<Long> permissionIds);

    SysRole getByCode(String code);
}
