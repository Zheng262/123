package com.wzut.venue.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.wzut.venue.common.BusinessException;
import com.wzut.venue.dto.RoleCreateRequest;
import com.wzut.venue.dto.RoleUpdateRequest;
import com.wzut.venue.entity.SysPermission;
import com.wzut.venue.entity.SysRole;
import com.wzut.venue.entity.SysRolePermission;
import com.wzut.venue.entity.SysUserRole;
import com.wzut.venue.mapper.SysPermissionMapper;
import com.wzut.venue.mapper.SysRoleMapper;
import com.wzut.venue.mapper.SysRolePermissionMapper;
import com.wzut.venue.mapper.SysUserRoleMapper;
import com.wzut.venue.service.RoleService;
import com.wzut.venue.vo.RoleVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/**
 * 角色管理服务实现。
 */
@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {

    /** 内置角色不可删除，避免误删导致系统无管理员 */
    private static final Set<String> BUILT_IN_ROLES = Set.of("ADMIN", "APPROVER", "USER");

    private final SysRoleMapper roleMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysPermissionMapper permissionMapper;

    @Override
    public List<RoleVO> list() {
        return roleMapper.selectList(new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId))
                .stream().map(this::toVO).toList();
    }

    @Override
    public RoleVO getById(Long id) {
        return toVO(requireRole(id));
    }

    @Override
    public RoleVO create(RoleCreateRequest request) {
        String code = request.getCode().trim();
        Long exists = roleMapper.selectCount(new LambdaQueryWrapper<SysRole>().eq(SysRole::getCode, code));
        if (exists != null && exists > 0) {
            throw BusinessException.conflict("角色编码已存在");
        }
        SysRole role = new SysRole();
        role.setCode(code);
        role.setName(request.getName().trim());
        role.setDescription(request.getDescription());
        roleMapper.insert(role);
        return getById(role.getId());
    }

    @Override
    public RoleVO update(Long id, RoleUpdateRequest request) {
        requireRole(id);
        SysRole role = new SysRole();
        role.setId(id);
        role.setName(request.getName().trim());
        role.setDescription(request.getDescription());
        roleMapper.updateById(role);
        return getById(id);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        SysRole role = requireRole(id);
        if (BUILT_IN_ROLES.contains(role.getCode())) {
            throw BusinessException.badRequest("内置角色不可删除");
        }
        Long userCount = userRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getRoleId, id));
        if (userCount != null && userCount > 0) {
            throw BusinessException.conflict("该角色仍被用户使用，请先调整用户角色");
        }
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, id));
        roleMapper.deleteById(id);
    }

    @Override
    @Transactional
    public RoleVO assignPermissions(Long id, List<Long> permissionIds) {
        requireRole(id);
        List<Long> distinctIds = permissionIds.stream().filter(java.util.Objects::nonNull).distinct().toList();
        if (!distinctIds.isEmpty()) {
            List<SysPermission> permissions = permissionMapper.selectBatchIds(distinctIds);
            if (permissions.size() != distinctIds.size()) {
                throw BusinessException.badRequest("存在不合法的权限 ID");
            }
        }
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, id));
        for (Long permissionId : distinctIds) {
            SysRolePermission rolePermission = new SysRolePermission();
            rolePermission.setRoleId(id);
            rolePermission.setPermissionId(permissionId);
            rolePermissionMapper.insert(rolePermission);
        }
        return getById(id);
    }

    @Override
    public SysRole getByCode(String code) {
        return roleMapper.selectOne(new LambdaQueryWrapper<SysRole>().eq(SysRole::getCode, code));
    }

    private SysRole requireRole(Long id) {
        SysRole role = roleMapper.selectById(id);
        if (role == null) {
            throw BusinessException.notFound("角色不存在");
        }
        return role;
    }

    private RoleVO toVO(SysRole role) {
        List<Long> permissionIds = rolePermissionMapper.selectList(
                        new LambdaQueryWrapper<SysRolePermission>()
                                .eq(SysRolePermission::getRoleId, role.getId())
                                .orderByAsc(SysRolePermission::getPermissionId))
                .stream().map(SysRolePermission::getPermissionId).toList();
        return RoleVO.builder()
                .id(role.getId())
                .code(role.getCode())
                .name(role.getName())
                .description(role.getDescription())
                .permissionIds(permissionIds)
                .createdAt(role.getCreatedAt())
                .build();
    }
}
