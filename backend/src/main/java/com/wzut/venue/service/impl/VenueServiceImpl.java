package com.wzut.venue.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wzut.venue.common.BusinessException;
import com.wzut.venue.common.PageResult;
import com.wzut.venue.dto.VenueCreateRequest;
import com.wzut.venue.dto.VenueUpdateRequest;
import com.wzut.venue.entity.Booking;
import com.wzut.venue.entity.Venue;
import com.wzut.venue.mapper.BookingMapper;
import com.wzut.venue.mapper.VenueMapper;
import com.wzut.venue.service.VenueService;
import com.wzut.venue.vo.VenueVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 场地管理服务实现。
 */
@Service
@RequiredArgsConstructor
public class VenueServiceImpl implements VenueService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private final VenueMapper venueMapper;
    private final BookingMapper bookingMapper;

    @Override
    public PageResult<VenueVO> page(long page, long size, String keyword, String category, Integer status) {
        LambdaQueryWrapper<Venue> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(Venue::getName, kw)
                    .or().like(Venue::getCode, kw)
                    .or().like(Venue::getBuilding, kw));
        }
        if (StringUtils.hasText(category)) {
            wrapper.eq(Venue::getCategory, category.trim());
        }
        if (status != null) {
            wrapper.eq(Venue::getStatus, status);
        }
        wrapper.orderByAsc(Venue::getId);
        Page<Venue> result = venueMapper.selectPage(new Page<>(page, size), wrapper);
        List<VenueVO> records = result.getRecords().stream().map(this::toVO).toList();
        return new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize(), result.getPages());
    }

    @Override
    public VenueVO getById(Long id) {
        return toVO(requireVenue(id));
    }

    @Override
    public VenueVO create(VenueCreateRequest request) {
        String code = request.getCode().trim();
        Long exists = venueMapper.selectCount(new LambdaQueryWrapper<Venue>().eq(Venue::getCode, code));
        if (exists != null && exists > 0) {
            throw BusinessException.conflict("场地编号已存在");
        }
        checkOpenHours(request.getOpenTime(), request.getCloseTime());
        Venue venue = new Venue();
        venue.setCode(code);
        venue.setName(request.getName().trim());
        venue.setCategory(request.getCategory());
        venue.setBuilding(request.getBuilding().trim());
        venue.setCapacity(request.getCapacity());
        venue.setOpenTime(request.getOpenTime());
        venue.setCloseTime(request.getCloseTime());
        venue.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        venue.setDescription(request.getDescription());
        venueMapper.insert(venue);
        return getById(venue.getId());
    }

    @Override
    public VenueVO update(Long id, VenueUpdateRequest request) {
        requireVenue(id);
        checkOpenHours(request.getOpenTime(), request.getCloseTime());
        venueMapper.update(null, new LambdaUpdateWrapper<Venue>()
                .eq(Venue::getId, id)
                .set(Venue::getName, request.getName().trim())
                .set(Venue::getCategory, request.getCategory())
                .set(Venue::getBuilding, request.getBuilding().trim())
                .set(Venue::getCapacity, request.getCapacity())
                .set(Venue::getOpenTime, request.getOpenTime())
                .set(Venue::getCloseTime, request.getCloseTime())
                .set(Venue::getStatus, request.getStatus())
                .set(Venue::getDescription, request.getDescription()));
        return getById(id);
    }

    @Override
    public void delete(Long id) {
        requireVenue(id);
        Long bookingCount = bookingMapper.selectCount(new LambdaQueryWrapper<Booking>().eq(Booking::getVenueId, id));
        if (bookingCount != null && bookingCount > 0) {
            throw BusinessException.conflict("该场地存在预约记录，无法删除，可改为停用");
        }
        venueMapper.deleteById(id);
    }

    private void checkOpenHours(java.time.LocalTime openTime, java.time.LocalTime closeTime) {
        if (!closeTime.isAfter(openTime)) {
            throw BusinessException.badRequest("开放结束时间必须晚于开始时间");
        }
    }

    private Venue requireVenue(Long id) {
        Venue venue = venueMapper.selectById(id);
        if (venue == null) {
            throw BusinessException.notFound("场地不存在");
        }
        return venue;
    }

    private VenueVO toVO(Venue venue) {
        return VenueVO.builder()
                .id(venue.getId())
                .code(venue.getCode())
                .name(venue.getName())
                .category(venue.getCategory())
                .building(venue.getBuilding())
                .capacity(venue.getCapacity())
                .openTime(venue.getOpenTime() == null ? null : venue.getOpenTime().format(TIME_FORMATTER))
                .closeTime(venue.getCloseTime() == null ? null : venue.getCloseTime().format(TIME_FORMATTER))
                .status(venue.getStatus())
                .description(venue.getDescription())
                .createdAt(venue.getCreatedAt())
                .updatedAt(venue.getUpdatedAt())
                .build();
    }
}
