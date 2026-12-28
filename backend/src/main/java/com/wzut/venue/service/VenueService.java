package com.wzut.venue.service;

import com.wzut.venue.common.PageResult;
import com.wzut.venue.dto.VenueCreateRequest;
import com.wzut.venue.dto.VenueUpdateRequest;
import com.wzut.venue.vo.VenueVO;

/**
 * 场地管理服务。
 */
public interface VenueService {

    PageResult<VenueVO> page(long page, long size, String keyword, String category, Integer status);

    VenueVO getById(Long id);

    VenueVO create(VenueCreateRequest request);

    VenueVO update(Long id, VenueUpdateRequest request);

    void delete(Long id);
}
