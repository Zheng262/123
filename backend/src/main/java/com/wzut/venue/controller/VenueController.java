package com.wzut.venue.controller;

import com.wzut.venue.common.PageResult;
import com.wzut.venue.common.Result;
import com.wzut.venue.dto.VenueCreateRequest;
import com.wzut.venue.dto.VenueUpdateRequest;
import com.wzut.venue.service.VenueService;
import com.wzut.venue.vo.VenueVO;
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
 * 场地管理接口。
 */
@Tag(name = "05-场地管理")
@Validated
@RestController
@RequestMapping("/api/venues")
@RequiredArgsConstructor
public class VenueController {

    private final VenueService venueService;

    @Operation(summary = "分页查询场地（支持关键字、类别、状态筛选）")
    @PreAuthorize("hasAuthority('venue:list')")
    @GetMapping
    public Result<PageResult<VenueVO>> page(
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "页码必须大于 0") long page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "每页条数必须大于 0")
            @Max(value = 100, message = "每页条数不能超过 100") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer status) {
        return Result.ok(venueService.page(page, size, keyword, category, status));
    }

    @Operation(summary = "查询场地详情")
    @PreAuthorize("hasAuthority('venue:list')")
    @GetMapping("/{id}")
    public Result<VenueVO> getById(@PathVariable Long id) {
        return Result.ok(venueService.getById(id));
    }

    @Operation(summary = "新增场地")
    @PreAuthorize("hasAuthority('venue:create')")
    @PostMapping
    public Result<VenueVO> create(@Valid @RequestBody VenueCreateRequest request) {
        return Result.ok(venueService.create(request));
    }

    @Operation(summary = "修改场地（含启用/停用）")
    @PreAuthorize("hasAuthority('venue:update')")
    @PutMapping("/{id}")
    public Result<VenueVO> update(@PathVariable Long id, @Valid @RequestBody VenueUpdateRequest request) {
        return Result.ok(venueService.update(id, request));
    }

    @Operation(summary = "删除场地")
    @PreAuthorize("hasAuthority('venue:delete')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        venueService.delete(id);
        return Result.ok();
    }
}
