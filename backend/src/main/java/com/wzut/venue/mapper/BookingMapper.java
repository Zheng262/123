package com.wzut.venue.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wzut.venue.entity.Booking;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

@Mapper
public interface BookingMapper extends BaseMapper<Booking> {

    /**
     * 统计同一场地在 [startTime, endTime) 内与之重叠的、已通过审批的预约数量（用于冲突检测）。
     * 区间重叠判定：已有预约.start &lt; 新预约.end 且 已有预约.end &gt; 新预约.start。
     *
     * @param excludeBookingId 编辑场景下排除当前预约单自身，新增时传 0
     */
    @Select("SELECT COUNT(1) FROM booking "
            + "WHERE venue_id = #{venueId} AND status = 'APPROVED' AND id <> #{excludeBookingId} "
            + "AND start_time < #{endTime} AND end_time > #{startTime}")
    long countConflict(@Param("venueId") Long venueId,
                       @Param("startTime") LocalDateTime startTime,
                       @Param("endTime") LocalDateTime endTime,
                       @Param("excludeBookingId") Long excludeBookingId);
}
