package com.wzut.venue.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wzut.venue.common.BusinessException;
import com.wzut.venue.common.PageResult;
import com.wzut.venue.dto.BookingActionRequest;
import com.wzut.venue.dto.BookingCreateRequest;
import com.wzut.venue.dto.BookingUpdateRequest;
import com.wzut.venue.entity.Booking;
import com.wzut.venue.entity.BookingLog;
import com.wzut.venue.entity.BookingStatus;
import com.wzut.venue.entity.SysUser;
import com.wzut.venue.entity.Venue;
import com.wzut.venue.mapper.BookingLogMapper;
import com.wzut.venue.mapper.BookingMapper;
import com.wzut.venue.mapper.SysUserMapper;
import com.wzut.venue.mapper.VenueMapper;
import com.wzut.venue.security.LoginUser;
import com.wzut.venue.security.SecurityUtils;
import com.wzut.venue.service.BookingService;
import com.wzut.venue.vo.BookingLogVO;
import com.wzut.venue.vo.BookingVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 预约服务实现：提交 / 修改 / 删除 / 取消 / 审批 / 驳回 / 核销 + 日志 + 归属校验 + 冲突检测。
 */
@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private static final String PERM_VIEW_ALL = "booking:view-all";
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    private static final Map<String, String> ACTION_LABELS = Map.of(
            "SUBMIT", "提交预约",
            "UPDATE", "修改预约",
            "APPROVE", "审批通过",
            "REJECT", "审批驳回",
            "CANCEL", "取消预约",
            "COMPLETE", "核销完成");

    private final BookingMapper bookingMapper;
    private final BookingLogMapper bookingLogMapper;
    private final VenueMapper venueMapper;
    private final SysUserMapper userMapper;

    // ------------------------------------------------------------------ 查询

    @Override
    public PageResult<BookingVO> pageMy(long page, long size, String status, String keyword) {
        return pageQuery(page, size, status, keyword, SecurityUtils.currentUserId());
    }

    @Override
    public PageResult<BookingVO> pageAll(long page, long size, String status, String keyword) {
        return pageQuery(page, size, status, keyword, null);
    }

    private PageResult<BookingVO> pageQuery(long page, long size, String status, String keyword, Long applicantId) {
        LambdaQueryWrapper<Booking> wrapper = new LambdaQueryWrapper<>();
        if (applicantId != null) {
            wrapper.eq(Booking::getApplicantId, applicantId);
        }
        if (StringUtils.hasText(status)) {
            if (BookingStatus.of(status.trim()) == null) {
                throw BusinessException.badRequest("非法的预约状态: " + status);
            }
            wrapper.eq(Booking::getStatus, status.trim());
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(Booking::getTitle, kw).or().like(Booking::getBookingNo, kw));
        }
        wrapper.orderByDesc(Booking::getCreatedAt).orderByDesc(Booking::getId);
        Page<Booking> result = bookingMapper.selectPage(new Page<>(page, size), wrapper);
        return new PageResult<>(toVOList(result.getRecords()), result.getTotal(),
                result.getCurrent(), result.getSize(), result.getPages());
    }

    @Override
    public BookingVO getById(Long id) {
        Booking booking = requireBooking(id);
        checkViewPermission(booking);
        return toVOList(List.of(booking)).get(0);
    }

    @Override
    public List<BookingLogVO> logs(Long id) {
        Booking booking = requireBooking(id);
        checkViewPermission(booking);
        List<BookingLog> logs = bookingLogMapper.selectList(
                new LambdaQueryWrapper<BookingLog>()
                        .eq(BookingLog::getBookingId, id)
                        .orderByAsc(BookingLog::getCreatedAt)
                        .orderByAsc(BookingLog::getId));
        return logs.stream().map(log -> BookingLogVO.builder()
                        .id(log.getId())
                        .bookingId(log.getBookingId())
                        .action(log.getAction())
                        .actionLabel(ACTION_LABELS.getOrDefault(log.getAction(), log.getAction()))
                        .operatorId(String.valueOf(log.getOperatorId()))
                        .operatorName(log.getOperatorName())
                        .fromStatus(log.getFromStatus())
                        .fromStatusLabel(labelOf(log.getFromStatus()))
                        .toStatus(log.getToStatus())
                        .toStatusLabel(labelOf(log.getToStatus()))
                        .remark(log.getRemark())
                        .createdAt(log.getCreatedAt())
                        .build())
                .toList();
    }

    // ------------------------------------------------------------------ 提交 / 修改 / 删除

    @Override
    @Transactional
    public BookingVO create(BookingCreateRequest request) {
        Venue venue = requireVenue(request.getVenueId());
        if (!Integer.valueOf(1).equals(venue.getStatus())) {
            throw BusinessException.badRequest("场地已停用，无法预约");
        }
        validateTime(request.getStartTime(), request.getEndTime(), venue);
        validateAttendees(request.getAttendeeCount(), venue);
        // 与已通过审批的预约做时段冲突检测
        checkTimeConflict(venue.getId(), request.getStartTime(), request.getEndTime(), 0L);

        Long userId = SecurityUtils.currentUserId();
        Booking booking = new Booking();
        booking.setBookingNo(generateBookingNo());
        booking.setVenueId(venue.getId());
        booking.setApplicantId(userId);
        booking.setTitle(request.getTitle().trim());
        booking.setPurpose(request.getPurpose());
        booking.setStartTime(request.getStartTime());
        booking.setEndTime(request.getEndTime());
        booking.setAttendeeCount(request.getAttendeeCount());
        booking.setStatus(BookingStatus.PENDING.name());
        bookingMapper.insert(booking);

        writeLog(booking.getId(), userId, "SUBMIT", null, BookingStatus.PENDING.name(), null);
        return toVOList(List.of(requireBooking(booking.getId()))).get(0);
    }

    @Override
    @Transactional
    public BookingVO update(Long id, BookingUpdateRequest request) {
        Booking booking = requireBooking(id);
        checkOwner(booking, "修改");
        if (!BookingStatus.PENDING.name().equals(booking.getStatus())) {
            throw BusinessException.conflict("只有待审批的预约可以修改，当前状态：" + labelOf(booking.getStatus()));
        }
        Long venueId = request.getVenueId() == null ? booking.getVenueId() : request.getVenueId();
        Venue venue = requireVenue(venueId);
        if (!Integer.valueOf(1).equals(venue.getStatus())) {
            throw BusinessException.badRequest("场地已停用，无法预约");
        }
        validateTime(request.getStartTime(), request.getEndTime(), venue);
        validateAttendees(request.getAttendeeCount(), venue);
        checkTimeConflict(venueId, request.getStartTime(), request.getEndTime(), booking.getId());

        bookingMapper.update(null, new LambdaUpdateWrapper<Booking>()
                .eq(Booking::getId, id)
                .eq(Booking::getStatus, BookingStatus.PENDING.name())
                .set(Booking::getVenueId, venueId)
                .set(Booking::getTitle, request.getTitle().trim())
                .set(Booking::getPurpose, request.getPurpose())
                .set(Booking::getStartTime, request.getStartTime())
                .set(Booking::getEndTime, request.getEndTime())
                .set(Booking::getAttendeeCount, request.getAttendeeCount()));
        writeLog(id, SecurityUtils.currentUserId(), "UPDATE",
                BookingStatus.PENDING.name(), BookingStatus.PENDING.name(), "修改预约信息");
        return getById(id);
    }

    @Override
    public void delete(Long id) {
        Booking booking = requireBooking(id);
        checkOwner(booking, "删除");
        String status = booking.getStatus();
        boolean deletable = BookingStatus.PENDING.name().equals(status)
                || BookingStatus.REJECTED.name().equals(status)
                || BookingStatus.CANCELLED.name().equals(status);
        if (!deletable) {
            throw BusinessException.conflict("当前状态（" + labelOf(status) + "）的预约不可删除，请先取消或等待核销完成");
        }
        // booking_log 上有 ON DELETE CASCADE，删除预约单会一并清理其流转日志
        bookingMapper.deleteById(id);
    }

    // ------------------------------------------------------------------ 状态流转

    @Override
    @Transactional
    public BookingVO cancel(Long id, String remark) {
        Booking booking = requireBooking(id);
        checkOwner(booking, "取消");
        if (!BookingStatus.canTransition(booking.getStatus(), BookingStatus.CANCELLED.name())) {
            throw BusinessException.conflict("当前状态（" + labelOf(booking.getStatus()) + "）的预约不可取消");
        }
        if (BookingStatus.APPROVED.name().equals(booking.getStatus())
                && !booking.getStartTime().isAfter(LocalDateTime.now())) {
            throw BusinessException.conflict("预约已经开始，无法取消");
        }
        changeStatus(booking, BookingStatus.CANCELLED, "CANCEL", remark, false);
        return getById(id);
    }

    @Override
    @Transactional
    public BookingVO approve(Long id, String remark) {
        Booking booking = requireBooking(id);
        if (!BookingStatus.canTransition(booking.getStatus(), BookingStatus.APPROVED.name())) {
            throw BusinessException.conflict("当前状态（" + labelOf(booking.getStatus()) + "）不允许审批通过");
        }
        Venue venue = requireVenue(booking.getVenueId());
        if (!Integer.valueOf(1).equals(venue.getStatus())) {
            throw BusinessException.conflict("该场地已停用，无法通过此预约");
        }
        // 审批时再校验一次冲突：防止同场地同时段出现两张已通过的预约单
        checkTimeConflict(booking.getVenueId(), booking.getStartTime(), booking.getEndTime(), booking.getId());
        changeStatus(booking, BookingStatus.APPROVED, "APPROVE", remark, true);
        return getById(id);
    }

    @Override
    @Transactional
    public BookingVO reject(Long id, String remark) {
        Booking booking = requireBooking(id);
        if (!BookingStatus.canTransition(booking.getStatus(), BookingStatus.REJECTED.name())) {
            throw BusinessException.conflict("当前状态（" + labelOf(booking.getStatus()) + "）不允许驳回");
        }
        if (!StringUtils.hasText(remark)) {
            throw BusinessException.badRequest("驳回时必须填写驳回原因");
        }
        changeStatus(booking, BookingStatus.REJECTED, "REJECT", remark.trim(), true);
        return getById(id);
    }

    @Override
    @Transactional
    public BookingVO complete(Long id, String remark) {
        Booking booking = requireBooking(id);
        if (!BookingStatus.canTransition(booking.getStatus(), BookingStatus.COMPLETED.name())) {
            throw BusinessException.conflict("只有已通过的预约可以核销，当前状态：" + labelOf(booking.getStatus()));
        }
        changeStatus(booking, BookingStatus.COMPLETED, "COMPLETE", remark, false);
        return getById(id);
    }

    /**
     * 统一的状态变更入口：先按状态机校验，再用 "WHERE status = 旧状态" 的条件更新保证并发安全，
     * 最后写入流转日志。
     */
    private void changeStatus(Booking booking, BookingStatus target, String action, String remark, boolean fillApprover) {
        String from = booking.getStatus();
        if (!BookingStatus.canTransition(from, target.name())) {
            throw BusinessException.conflict("当前状态（" + labelOf(from) + "）不允许该操作");
        }
        Long operatorId = SecurityUtils.currentUserId();
        LambdaUpdateWrapper<Booking> wrapper = new LambdaUpdateWrapper<Booking>()
                .eq(Booking::getId, booking.getId())
                .eq(Booking::getStatus, from)
                .set(Booking::getStatus, target.name());
        if (fillApprover) {
            wrapper.set(Booking::getApproverId, operatorId)
                    .set(Booking::getApproveRemark, StringUtils.hasText(remark) ? remark.trim() : null)
                    .set(Booking::getApprovedAt, LocalDateTime.now());
        }
        int rows = bookingMapper.update(null, wrapper);
        if (rows == 0) {
            throw BusinessException.conflict("预约状态已被其他人变更，请刷新后重试");
        }
        writeLog(booking.getId(), operatorId, action, from, target.name(), remark);
    }

    // ------------------------------------------------------------------ 校验与工具

    private void validateTime(LocalDateTime start, LocalDateTime end, Venue venue) {
        if (!end.isAfter(start)) {
            throw BusinessException.badRequest("结束时间必须晚于开始时间");
        }
        if (!start.toLocalDate().equals(end.toLocalDate())) {
            throw BusinessException.badRequest("一次预约只能选择同一天内的连续时段");
        }
        if (start.isBefore(LocalDateTime.now())) {
            throw BusinessException.badRequest("预约开始时间必须晚于当前时间");
        }
        LocalTime startTime = start.toLocalTime();
        LocalTime endTime = end.toLocalTime();
        if (startTime.isBefore(venue.getOpenTime()) || endTime.isAfter(venue.getCloseTime())) {
            throw BusinessException.badRequest("预约时段超出场地的开放时间（"
                    + venue.getOpenTime().format(TIME_FORMATTER) + "-"
                    + venue.getCloseTime().format(TIME_FORMATTER) + "）");
        }
    }

    private void validateAttendees(Integer attendeeCount, Venue venue) {
        if (attendeeCount != null && attendeeCount > venue.getCapacity()) {
            throw BusinessException.badRequest("使用人数（" + attendeeCount + "）超过场地容纳人数（"
                    + venue.getCapacity() + "）");
        }
    }

    private void checkTimeConflict(Long venueId, LocalDateTime start, LocalDateTime end, Long excludeBookingId) {
        long conflict = bookingMapper.countConflict(venueId, start, end, excludeBookingId);
        if (conflict > 0) {
            throw BusinessException.conflict("该场地在所选时段已被其他已通过的预约占用，请调整时间或更换场地");
        }
    }

    private void checkOwner(Booking booking, String action) {
        if (!SecurityUtils.currentUserId().equals(booking.getApplicantId())) {
            throw BusinessException.forbidden("无权" + action + "他人的预约单");
        }
    }

    private void checkViewPermission(Booking booking) {
        LoginUser current = SecurityUtils.currentUser();
        boolean isOwner = current.getUserId().equals(booking.getApplicantId());
        boolean canViewAll = current.getPermissions().contains(PERM_VIEW_ALL);
        if (!isOwner && !canViewAll) {
            throw BusinessException.forbidden("无权查看他人的预约单");
        }
    }

    private Booking requireBooking(Long id) {
        Booking booking = bookingMapper.selectById(id);
        if (booking == null) {
            throw BusinessException.notFound("预约单不存在");
        }
        return booking;
    }

    private Venue requireVenue(Long id) {
        Venue venue = venueMapper.selectById(id);
        if (venue == null) {
            throw BusinessException.notFound("场地不存在");
        }
        return venue;
    }

    private void writeLog(Long bookingId, Long operatorId, String action,
                          String fromStatus, String toStatus, String remark) {
        SysUser operator = userMapper.selectById(operatorId);
        BookingLog log = new BookingLog();
        log.setBookingId(bookingId);
        log.setOperatorId(operatorId);
        log.setOperatorName(operator == null ? "" : operator.getNickname());
        log.setAction(action);
        log.setFromStatus(fromStatus);
        log.setToStatus(toStatus);
        log.setRemark(remark);
        bookingLogMapper.insert(log);
    }

    private String generateBookingNo() {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int random = ThreadLocalRandom.current().nextInt(1000);
        return "BK" + time + String.format("%03d", random);
    }

    private String labelOf(String status) {
        if (status == null) {
            return null;
        }
        BookingStatus bookingStatus = BookingStatus.of(status);
        return bookingStatus == null ? status : bookingStatus.getLabel();
    }

    private List<BookingVO> toVOList(List<Booking> bookings) {
        if (bookings.isEmpty()) {
            return List.of();
        }
        Set<Long> venueIds = bookings.stream().map(Booking::getVenueId).collect(Collectors.toSet());
        Set<Long> userIds = new HashSet<>();
        for (Booking booking : bookings) {
            userIds.add(booking.getApplicantId());
            if (booking.getApproverId() != null) {
                userIds.add(booking.getApproverId());
            }
        }
        Map<Long, Venue> venueMap = venueMapper.selectBatchIds(venueIds).stream()
                .collect(Collectors.toMap(Venue::getId, Function.identity()));
        Map<Long, SysUser> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));
        List<BookingVO> result = new ArrayList<>(bookings.size());
        for (Booking booking : bookings) {
            Venue venue = venueMap.get(booking.getVenueId());
            SysUser applicant = userMap.get(booking.getApplicantId());
            SysUser approver = booking.getApproverId() == null ? null : userMap.get(booking.getApproverId());
            result.add(BookingVO.builder()
                    .id(booking.getId())
                    .bookingNo(booking.getBookingNo())
                    .venueId(booking.getVenueId())
                    .venueName(venue == null ? null : venue.getName())
                    .venueBuilding(venue == null ? null : venue.getBuilding())
                    .applicantId(booking.getApplicantId())
                    .applicantName(applicant == null ? null : applicant.getNickname())
                    .title(booking.getTitle())
                    .purpose(booking.getPurpose())
                    .startTime(booking.getStartTime())
                    .endTime(booking.getEndTime())
                    .attendeeCount(booking.getAttendeeCount())
                    .status(booking.getStatus())
                    .statusLabel(labelOf(booking.getStatus()))
                    .approverId(booking.getApproverId())
                    .approverName(approver == null ? null : approver.getNickname())
                    .approveRemark(booking.getApproveRemark())
                    .approvedAt(booking.getApprovedAt())
                    .createdAt(booking.getCreatedAt())
                    .updatedAt(booking.getUpdatedAt())
                    .build());
        }
        return result;
    }
}
