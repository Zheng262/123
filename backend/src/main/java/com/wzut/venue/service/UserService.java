package com.wzut.venue.service;

import com.wzut.venue.common.PageResult;
import com.wzut.venue.dto.UserCreateRequest;
import com.wzut.venue.dto.UserUpdateRequest;
import com.wzut.venue.vo.UserVO;

import java.util.List;

/**
 * 用户管理服务（RBAC 的一部分）。
 */
public interface UserService {

    PageResult<UserVO> page(long page, long size, String keyword, Integer status, String roleCode);

    UserVO getById(Long id);

    UserVO create(UserCreateRequest request);

    UserVO update(Long id, UserUpdateRequest request);

    void delete(Long id);

    UserVO updateStatus(Long id, Integer status);

    UserVO assignRoles(Long id, List<Long> roleIds);
}
