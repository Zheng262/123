package com.wzut.venue.entity;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * 预约单状态与合法流转规则。
 * 任何状态变更都必须经过 {@link #canTransition(String, String)} 校验，
 * 非法跳转（例如 已驳回 -> 已通过、已完成 -> 已取消）会被业务层拒绝。
 */
public enum BookingStatus {

    /** 待审批：申请人提交后的初始状态 */
    PENDING("待审批"),
    /** 已通过：场地管理员审批通过 */
    APPROVED("已通过"),
    /** 已驳回：场地管理员驳回 */
    REJECTED("已驳回"),
    /** 已取消：申请人主动撤销 */
    CANCELLED("已取消"),
    /** 已完成：活动结束，管理员核销 */
    COMPLETED("已完成");

    private final String label;

    BookingStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * 合法流转表：
     * PENDING   -> APPROVED（审批通过）、REJECTED（驳回）、CANCELLED（申请人撤销）
     * APPROVED  -> COMPLETED（核销）、CANCELLED（活动开始前申请人撤销）
     * 其余为终态，不允许再变更。
     */
    private static final Map<BookingStatus, Set<BookingStatus>> TRANSITIONS = Map.of(
            PENDING, EnumSet.of(APPROVED, REJECTED, CANCELLED),
            APPROVED, EnumSet.of(COMPLETED, CANCELLED),
            REJECTED, Collections.emptySet(),
            CANCELLED, Collections.emptySet(),
            COMPLETED, Collections.emptySet()
    );

    public static BookingStatus of(String value) {
        for (BookingStatus status : values()) {
            if (status.name().equals(value)) {
                return status;
            }
        }
        return null;
    }

    public static boolean canTransition(String from, String to) {
        BookingStatus fromStatus = of(from);
        BookingStatus toStatus = of(to);
        if (fromStatus == null || toStatus == null) {
            return false;
        }
        return TRANSITIONS.getOrDefault(fromStatus, Collections.emptySet()).contains(toStatus);
    }
}
