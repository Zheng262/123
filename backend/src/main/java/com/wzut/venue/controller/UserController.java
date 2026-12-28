package com.wzut.venue.controller;

import com.wzut.venue.common.PageResult;
import com.wzut.venue.common.Result;
import com.wzut.venue.dto.AssignRoleRequest;
import com.wzut.venue.dto.UserCreateRequest;
import com.wzut.venue.dto.UserStatusRequest;
import com.wzut.venue.dto.UserUpdateRequest;
import com.wzut.venue.service.UserService;
import com.wzut.venue.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户管理接口（RBAC）：增删改查、启用/禁用、分配角色。
 */
@Tag(name = "02-用户管理")
@Validated
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "分页查询用户（支持关键字、状态、角色筛选）")
    @PreAuthorize("hasAuthority('sys:user:list')")
    @GetMapping
    public Result<PageResult<UserVO>> page(
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "页码必须大于 0") long page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "每页条数必须大于 0")
            @Max(value = 100, message = "每页条数不能超过 100") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String roleCode) {
        return Result.ok(userService.page(page, size, keyword, status, roleCode));
    }

    @Operation(summary = "查询用户详情")
    @PreAuthorize("hasAuthority('sys:user:list')")
    @GetMapping("/{id}")
    public Result<UserVO> getById(@PathVariable Long id) {
        return Result.ok(userService.getById(id));
    }

    @Operation(summary = "新增用户")
    @PreAuthorize("hasAuthority('sys:user:create')")
    @PostMapping
    public Result<UserVO> create(@Valid @RequestBody UserCreateRequest request) {
        return Result.ok(userService.create(request));
    }

    @Operation(summary = "修改用户基本信息")
    @PreAuthorize("hasAuthority('sys:user:update')")
    @PutMapping("/{id}")
    public Result<UserVO> update(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request) {
        return Result.ok(userService.update(id, request));
    }

    @Operation(summary = "删除用户")
    @PreAuthorize("hasAuthority('sys:user:delete')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "启用/禁用用户")
    @PreAuthorize("hasAuthority('sys:user:status')")
    @PutMapping("/{id}/status")
    public Result<UserVO> updateStatus(@PathVariable Long id, @Valid @RequestBody UserStatusRequest request) {
        return Result.ok(userService.updateStatus(id, request.getStatus()));
    }

    @Operation(summary = "给用户分配角色（整体覆盖）")
    @PreAuthorize("hasAuthority('sys:user:assign-role')")
    @PutMapping("/{id}/roles")
    public Result<UserVO> assignRoles(@PathVariable Long id, @Valid @RequestBody AssignRoleRequest request) {
        return Result.ok(userService.assignRoles(id, request.getRoleIds()));
    }
}
