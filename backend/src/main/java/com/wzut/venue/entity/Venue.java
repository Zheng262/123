package com.wzut.venue.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 场地实体（venue）。
 */
@Data
@TableName("venue")
public class Venue {

    @TableId(type = IdType.AUTO)
    private Long id;
    /** 场地编号，唯一 */
    private String code;
    private String name;
    /** 教室 / 会议室 / 报告厅 / 体育场馆 */
    private String category;
    private String building;
    private Integer capacity;
    private LocalTime openTime;
    private LocalTime closeTime;
    /** 1 可用 0 停用 */
    private Integer status;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
