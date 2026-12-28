package com.wzut.venue.service;

import com.wzut.venue.common.PageResult;
import com.wzut.venue.dto.BookingCreateRequest;
import com.wzut.venue.dto.BookingUpdateRequest;
import com.wzut.venue.vo.BookingLogVO;
import com.wzut.venue.vo.BookingVO;

import java.util.List;

/**
 * 预约服务：含跨角色的状态流转与数据归属校验。
 */
public interface BookingService {

    PageResult<BookingVO> pageMy(long page, long size, String status, String keyword);

    PageResult<BookingVO> pageAll(long page, long size, String status, String keyword);

    BookingVO getById(Long id);

    BookingVO create(BookingCreateRequest request);

    BookingVO update(Long id, BookingUpdateRequest request);

    void delete(Long id);

    BookingVO cancel(Long id, String remark);

    BookingVO approve(Long id, String remark);

    BookingVO reject(Long id, String remark);

    BookingVO complete(Long id, String remark);

    List<BookingLogVO> logs(Long id);
}
