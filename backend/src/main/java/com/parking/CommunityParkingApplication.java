package com.parking;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 小区停车位管理系统启动类
 */
@SpringBootApplication
@MapperScan("com.parking.mapper")
public class CommunityParkingApplication {
    public static void main(String[] args) {
        SpringApplication.run(CommunityParkingApplication.class, args);
    }
}
