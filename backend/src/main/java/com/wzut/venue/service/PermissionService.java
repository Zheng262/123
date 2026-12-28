package com.wzut.venue.service;

import com.wzut.venue.vo.PermissionVO;

import java.util.List;

/**
 * 权限查询服务（权限项由脚本初始化，运行期只读）。
 */
public interface PermissionService {

    List<PermissionVO> listAll();
}
