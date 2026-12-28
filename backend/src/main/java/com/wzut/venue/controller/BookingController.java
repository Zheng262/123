package com.wzut.venue.controller;

import com.wzut.venue.common.PageResult;
import com.wzut.venue.common.Result;
import com.wzut.venue.dto.BookingActionRequest;
import com.wzut.venue.dto.BookingCreateRequest;
import com.wzut.venue.dto.BookingUpdateRequest;
import com.wzut.venue.service.BookingService;
import com.wzut.venue.vo.BookingLogVO;
import com.wzut.venue.vo.BookingVO;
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

import java.util.List;

/**
 * 预约接口：申请人提交/修改/取消/删除，场地管理员审批/驳回/核销。
 */
@Tag(name = "06-预约管理")
@Validated
@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @Operation(summary = "分页查询我的预约（仅本人）")
    @PreAuthorize("hasAuthority('booking:list')")
    @GetMapping
    public Result<PageResult<BookingVO>> pageMy(
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "页码必须大于 0") long page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "每页条数必须大于 0")
            @Max(value = 100, message = "每页条数不能超过 100") long size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        return Result.ok(bookingService.pageMy(page, size, status, keyword));
    }

    @Operation(summary = "分页查询全部预约（需 booking:view-all）")
    @PreAuthorize("hasAuthority('booking:view-all')")
    @GetMapping("/all")
    public Result<PageResult<BookingVO>> pageAll(
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "页码必须大于 0") long page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "每页条数必须大于 0")
            @Max(value = 100, message = "每页条数不能超过 100") long size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        return Result.ok(bookingService.pageAll(page, size, status, keyword));
    }

    @Operation(summary = "查询预约单详情（本人或具备 booking:view-all）")
    @PreAuthorize("hasAuthority('booking:list')")
    @GetMapping("/{id}")
    public Result<BookingVO> getById(@PathVariable Long id) {
        return Result.ok(bookingService.getById(id));
    }

    @Operation(summary = "查询预约流转日志（本人或具备 booking:view-all）")
    @PreAuthorize("hasAuthority('booking:list')")
    @GetMapping("/{id}/logs")
    public Result<List<BookingLogVO>> logs(@PathVariable Long id) {
        return Result.ok(bookingService.logs(id));
    }

    @Operation(summary = "提交预约申请（状态变为待审批）")
    @PreAuthorize("hasAuthority('booking:create')")
    @PostMapping
    public Result<BookingVO> create(@Valid @RequestBody BookingCreateRequest request) {
        return Result.ok(bookingService.create(request));
    }

    @Operation(summary = "修改本人的待审批预约")
    @PreAuthorize("hasAuthority('booking:update')")
    @PutMapping("/{id}")
    public Result<BookingVO> update(@PathVariable Long id, @Valid @RequestBody BookingUpdateRequest request) {
        return Result.ok(bookingService.update(id, request));
    }

    @Operation(summary = "删除本人的预约（仅待审批/已驳回/已取消）")
    @PreAuthorize("hasAuthority('booking:delete')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        bookingService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "申请人取消预约（待审批或已通过且未开始）")
    @PreAuthorize("hasAuthority('booking:cancel')")
    @PutMapping("/{id}/cancel")
    public Result<BookingVO> cancel(@PathVariable Long id,
                                    @Valid @RequestBody(required = false) BookingActionRequest request) {
        return Result.ok(bookingService.cancel(id, request == null ? null : request.getRemark()));
    }

    @Operation(summary = "场地管理员审批通过（待审批 -> 已通过）")
    @PreAuthorize("hasAuthority('booking:approve')")
    @PutMapping("/{id}/approve")
    public Result<BookingVO> approve(@PathVariable Long id,
                                     @Valid @RequestBody(required = false) BookingActionRequest request) {
        return Result.ok(bookingService.approve(id, request == null ? null : request.getRemark()));
    }

    @Operation(summary = "场地管理员驳回（待审批 -> 已驳回，必须填写原因）")
    @PreAuthorize("hasAuthority('booking:reject')")
    @PutMapping("/{id}/reject")
    public Result<BookingVO> reject(@PathVariable Long id,
                                    @Valid @RequestBody(required = false) BookingActionRequest request) {
        return Result.ok(bookingService.reject(id, request == null ? null : request.getRemark()));
    }

    @Operation(summary = "场地管理员核销（已通过 -> 已完成）")
    @PreAuthorize("hasAuthority('booking:complete')")
    @PutMapping("/{id}/complete")
    public Result<BookingVO> complete(@PathVariable Long id,
                                      @Valid @RequestBody(required = false) BookingActionRequest request) {
        return Result.ok(bookingService.complete(id, request == null ? null : request.getRemark()));
    }
}
