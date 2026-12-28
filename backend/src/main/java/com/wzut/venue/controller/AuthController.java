package com.wzut.venue.controller;

import com.wzut.venue.common.Result;
import com.wzut.venue.dto.LoginRequest;
import com.wzut.venue.dto.RegisterRequest;
import com.wzut.venue.service.AuthService;
import com.wzut.venue.vo.LoginVO;
import com.wzut.venue.vo.ProfileVO;
import com.wzut.venue.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口：注册 / 登录 / 退出登录 / 当前用户权限。
 */
@Tag(name = "01-认证管理")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "注册（默认分配普通师生角色 USER）")
    @PostMapping("/register")
    public Result<UserVO> register(@Valid @RequestBody RegisterRequest request) {
        return Result.ok(authService.register(request));
    }

    @Operation(summary = "登录，返回 JWT 令牌及当前用户的角色、权限")
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @Operation(summary = "退出登录（服务端使当前用户已签发令牌全部失效）")
    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout();
        return Result.ok();
    }

    @Operation(summary = "获取当前登录用户的角色与权限列表")
    @GetMapping("/me")
    public Result<ProfileVO> me() {
        return Result.ok(authService.currentProfile());
    }
}
