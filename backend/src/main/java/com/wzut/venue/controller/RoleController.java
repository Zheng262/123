package com.wzut.venue.controller;

import com.wzut.venue.common.Result;
import com.wzut.venue.dto.AssignPermissionRequest;
import com.wzut.venue.dto.RoleCreateRequest;
import com.wzut.venue.dto.RoleUpdateRequest;
import com.wzut.venue.service.RoleService;
import com.wzut.venue.vo.RoleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 角色管理接口（RBAC）：增删改查与分配权限。
 */
@Tag(name = "03-角色管理")
@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    @Operation(summary = "查询全部角色（含各角色已分配的权限 ID）")
    @PreAuthorize("hasAuthority('sys:role:list')")
    @GetMapping
    public Result<List<RoleVO>> list() {
        return Result.ok(roleService.list());
    }

    @Operation(summary = "查询角色详情")
    @PreAuthorize("hasAuthority('sys:role:list')")
    @GetMapping("/{id}")
    public Result<RoleVO> getById(@PathVariable Long id) {
        return Result.ok(roleService.getById(id));
    }

    @Operation(summary = "新增角色")
    @PreAuthorize("hasAuthority('sys:role:create')")
    @PostMapping
    public Result<RoleVO> create(@Valid @RequestBody RoleCreateRequest request) {
        return Result.ok(roleService.create(request));
    }

    @Operation(summary = "修改角色信息")
    @PreAuthorize("hasAuthority('sys:role:update')")
    @PutMapping("/{id}")
    public Result<RoleVO> update(@PathVariable Long id, @Valid @RequestBody RoleUpdateRequest request) {
        return Result.ok(roleService.update(id, request));
    }

    @Operation(summary = "删除角色")
    @PreAuthorize("hasAuthority('sys:role:delete')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        roleService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "给角色分配权限（整体覆盖，提交后立即生效）")
    @PreAuthorize("hasAuthority('sys:role:assign-permission')")
    @PutMapping("/{id}/permissions")
    public Result<RoleVO> assignPermissions(@PathVariable Long id,
                                            @Valid @RequestBody AssignPermissionRequest request) {
        return Result.ok(roleService.assignPermissions(id, request.getPermissionIds()));
    }
}
