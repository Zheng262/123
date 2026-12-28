package com.wzut.venue.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.wzut.venue.common.BusinessException;
import com.wzut.venue.dto.LoginRequest;
import com.wzut.venue.dto.RegisterRequest;
import com.wzut.venue.entity.SysRole;
import com.wzut.venue.entity.SysUser;
import com.wzut.venue.entity.SysUserRole;
import com.wzut.venue.mapper.SysPermissionMapper;
import com.wzut.venue.mapper.SysRoleMapper;
import com.wzut.venue.mapper.SysUserMapper;
import com.wzut.venue.mapper.SysUserRoleMapper;
import com.wzut.venue.security.JwtUtil;
import com.wzut.venue.security.LoginUser;
import com.wzut.venue.security.SecurityUtils;
import com.wzut.venue.service.AuthService;
import com.wzut.venue.vo.LoginVO;
import com.wzut.venue.vo.ProfileVO;
import com.wzut.venue.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 认证服务实现。
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    /** 新注册用户默认分配的最低权限角色 */
    private static final String DEFAULT_ROLE_CODE = "USER";

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysPermissionMapper permissionMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Override
    @Transactional
    public UserVO register(RegisterRequest request) {
        String username = request.getUsername().trim();
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (exists != null && exists > 0) {
            throw BusinessException.conflict("用户名已被注册");
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        // 密码使用 BCrypt 加盐哈希后入库，数据库不保存明文
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(StringUtils.hasText(request.getNickname()) ? request.getNickname().trim() : username);
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setStatus(1);
        user.setTokenVersion(0);
        userMapper.insert(user);

        SysRole defaultRole = roleMapper.selectOne(
                new LambdaQueryWrapper<SysRole>().eq(SysRole::getCode, DEFAULT_ROLE_CODE));
        if (defaultRole == null) {
            throw BusinessException.conflict("系统未初始化默认角色 USER，请先执行 data.sql");
        }
        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(user.getId());
        userRole.setRoleId(defaultRole.getId());
        userRoleMapper.insert(userRole);

        return toUserVO(user);
    }

    @Override
    public LoginVO login(LoginRequest request) {
        SysUser user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, request.getUsername().trim()));
        // 用户不存在与密码错误返回完全相同的提示，避免账号枚举
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw BusinessException.unauthorized("用户名或密码错误");
        }
        if (!Integer.valueOf(1).equals(user.getStatus())) {
            throw BusinessException.forbidden("账号已被禁用，请联系管理员");
        }
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getTokenVersion());
        return LoginVO.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getExpireSeconds())
                .userInfo(buildProfile(user))
                .build();
    }

    @Override
    public void logout() {
        Long userId = SecurityUtils.currentUserId();
        // 令牌版本号 +1：该用户此前签发的所有 JWT 立即失效，再用旧 Token 请求接口会返回 401
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, userId)
                .setSql("token_version = token_version + 1"));
    }

    @Override
    public ProfileVO currentProfile() {
        Long userId = SecurityUtils.currentUserId();
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.unauthorized("用户不存在或已被删除");
        }
        return buildProfile(user);
    }

    private ProfileVO buildProfile(SysUser user) {
        List<String> roleCodes = roleMapper.selectRolesByUserId(user.getId())
                .stream().map(SysRole::getCode).toList();
        List<String> permissions = permissionMapper.selectPermCodesByUserId(user.getId());
        return ProfileVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .email(user.getEmail())
                .phone(user.getPhone())
                .roles(roleCodes)
                .permissions(permissions)
                .build();
    }

    private UserVO toUserVO(SysUser user) {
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
