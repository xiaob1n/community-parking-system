package com.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 停车区域实体
 */
@Data
@TableName("parking_zone")
public class ParkingZone {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String zoneCode;
    private String zoneName;
    private String locationType;
    private String description;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
