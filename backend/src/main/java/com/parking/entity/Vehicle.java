package com.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 业主车辆实体
 */
@Data
@TableName("vehicle")
public class Vehicle {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long ownerId;
    private String plateNo;
    private String brandModel;
    private String color;
    private String vehicleType;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
