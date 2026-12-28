package com.wzut.venue.controller;

import com.wzut.venue.common.Result;
import com.wzut.venue.service.PermissionService;
import com.wzut.venue.vo.PermissionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 权限项查询接口（分配角色权限时供管理员选择）。
 */
@Tag(name = "04-权限项")
@RestController
@RequestMapping("/api/permissions")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionService permissionService;

    @Operation(summary = "查询全部权限项")
    @PreAuthorize("hasAuthority('sys:permission:list')")
    @GetMapping
    public Result<List<PermissionVO>> listAll() {
        return Result.ok(permissionService.listAll());
    }
}
