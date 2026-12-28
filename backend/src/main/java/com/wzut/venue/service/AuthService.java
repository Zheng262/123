package com.wzut.venue.service;

import com.wzut.venue.dto.LoginRequest;
import com.wzut.venue.dto.RegisterRequest;
import com.wzut.venue.vo.LoginVO;
import com.wzut.venue.vo.ProfileVO;
import com.wzut.venue.vo.UserVO;

/**
 * 认证服务：注册、登录、退出、当前用户信息。
 */
public interface AuthService {

    UserVO register(RegisterRequest request);

    LoginVO login(LoginRequest request);

    void logout();

    ProfileVO currentProfile();
}
