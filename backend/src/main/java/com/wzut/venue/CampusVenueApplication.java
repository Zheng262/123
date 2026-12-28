package com.wzut.venue;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 校园场地预约系统 后端启动类。
 */
@SpringBootApplication
@MapperScan("com.wzut.venue.mapper")
public class CampusVenueApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusVenueApplication.class, args);
    }
}
