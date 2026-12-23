package com.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 停车位实体
 */
@Data
@TableName("parking_space")
public class ParkingSpace {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String spaceNo;
    private Long zoneId;
    private String spaceType;
    private String status;
    private Long ownerId;
    private Long vehicleId;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
