package com.wzut.venue.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wzut.venue.common.BusinessException;
import com.wzut.venue.common.PageResult;
import com.wzut.venue.dto.UserCreateRequest;
import com.wzut.venue.dto.UserUpdateRequest;
import com.wzut.venue.entity.Booking;
import com.wzut.venue.entity.SysRole;
import com.wzut.venue.entity.SysUser;
import com.wzut.venue.entity.SysUserRole;
import com.wzut.venue.mapper.BookingMapper;
import com.wzut.venue.mapper.SysRoleMapper;
import com.wzut.venue.mapper.SysUserMapper;
import com.wzut.venue.mapper.SysUserRoleMapper;
import com.wzut.venue.security.SecurityUtils;
import com.wzut.venue.service.UserService;
import com.wzut.venue.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 用户管理服务实现。
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final String DEFAULT_ROLE_CODE = "USER";

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final BookingMapper bookingMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public PageResult<UserVO> page(long page, long size, String keyword, Integer status, String roleCode) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(SysUser::getUsername, kw)
                    .or().like(SysUser::getNickname, kw)
                    .or().like(SysUser::getEmail, kw));
        }
        if (status != null) {
            wrapper.eq(SysUser::getStatus, status);
        }
        if (StringUtils.hasText(roleCode)) {
            // 按角色编码筛选：用 EXISTS 子查询避免 join 造成重复行，{0} 为参数占位符
            wrapper.exists("SELECT 1 FROM sys_user_role ur JOIN sys_role r ON r.id = ur.role_id "
                    + "WHERE ur.user_id = sys_user.id AND r.code = {0}", roleCode.trim());
        }
        wrapper.orderByAsc(SysUser::getId);
        Page<SysUser> result = userMapper.selectPage(new Page<>(page, size), wrapper);
        List<UserVO> records = result.getRecords().stream().map(this::toVO).toList();
        return new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize(), result.getPages());
    }

    @Override
    public UserVO getById(Long id) {
        return toVO(requireUser(id));
    }

    @Override
    @Transactional
    public UserVO create(UserCreateRequest request) {
        String username = request.getUsername().trim();
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (exists != null && exists > 0) {
            throw BusinessException.conflict("用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(StringUtils.hasText(request.getNickname()) ? request.getNickname().trim() : username);
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setStatus(1);
        user.setTokenVersion(0);
        userMapper.insert(user);

        List<Long> roleIds = request.getRoleIds();
        if (roleIds == null || roleIds.isEmpty()) {
            SysRole defaultRole = roleMapper.selectOne(
                    new LambdaQueryWrapper<SysRole>().eq(SysRole::getCode, DEFAULT_ROLE_CODE));
            if (defaultRole == null) {
                throw BusinessException.conflict("系统未初始化默认角色 USER");
            }
            roleIds = List.of(defaultRole.getId());
        }
        bindRoles(user.getId(), roleIds);
        return getById(user.getId());
    }

    @Override
    public UserVO update(Long id, UserUpdateRequest request) {
        requireUser(id);
        LambdaUpdateWrapper<SysUser> wrapper = new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, id)
                .set(SysUser::getEmail, request.getEmail())
                .set(SysUser::getPhone, request.getPhone());
        if (StringUtils.hasText(request.getNickname())) {
            wrapper.set(SysUser::getNickname, request.getNickname().trim());
        }
        userMapper.update(null, wrapper);
        return getById(id);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (SecurityUtils.currentUserId().equals(id)) {
            throw BusinessException.badRequest("不能删除当前登录的账号");
        }
        requireUser(id);
        Long ownBookings = bookingMapper.selectCount(new LambdaQueryWrapper<Booking>().eq(Booking::getApplicantId, id));
        Long approvedBookings = bookingMapper.selectCount(new LambdaQueryWrapper<Booking>().eq(Booking::getApproverId, id));
        if ((ownBookings != null && ownBookings > 0) || (approvedBookings != null && approvedBookings > 0)) {
            throw BusinessException.conflict("该用户存在关联的预约记录，无法删除，可改为禁用账号");
        }
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        userMapper.deleteById(id);
    }

    @Override
    public UserVO updateStatus(Long id, Integer status) {
        if (SecurityUtils.currentUserId().equals(id) && Integer.valueOf(0).equals(status)) {
            throw BusinessException.badRequest("不能禁用当前登录的账号");
        }
        requireUser(id);
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, id)
                .set(SysUser::getStatus, status));
        return getById(id);
    }

    @Override
    @Transactional
    public UserVO assignRoles(Long id, List<Long> roleIds) {
        requireUser(id);
        List<Long> distinctIds = roleIds.stream().distinct().toList();
        List<SysRole> roles = roleMapper.selectBatchIds(distinctIds);
        if (roles.size() != distinctIds.size()) {
            throw BusinessException.badRequest("存在不合法的角色 ID");
        }
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        for (Long roleId : distinctIds) {
            SysUserRole userRole = new SysUserRole();
            userRole.setUserId(id);
            userRole.setRoleId(roleId);
            userRoleMapper.insert(userRole);
        }
        return getById(id);
    }

    private void bindRoles(Long userId, List<Long> roleIds) {
        List<Long> distinctIds = roleIds.stream().distinct().toList();
        List<SysRole> roles = roleMapper.selectBatchIds(distinctIds);
        if (roles.size() != distinctIds.size()) {
            throw BusinessException.badRequest("存在不合法的角色 ID");
        }
        for (Long roleId : distinctIds) {
            SysUserRole userRole = new SysUserRole();
            userRole.setUserId(userId);
            userRole.setRoleId(roleId);
            userRoleMapper.insert(userRole);
        }
    }

    private SysUser requireUser(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        return user;
    }

    private UserVO toVO(SysUser user) {
        List<SysRole> roles = roleMapper.selectRolesByUserId(user.getId());
        return UserVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .email(user.getEmail())
                .phone(user.getPhone())
                .status(user.getStatus())
                .roleIds(roles.stream().map(SysRole::getId).toList())
                .roleCodes(roles.stream().map(SysRole::getCode).toList())
                .roleNames(roles.stream().map(SysRole::getName).toList())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
