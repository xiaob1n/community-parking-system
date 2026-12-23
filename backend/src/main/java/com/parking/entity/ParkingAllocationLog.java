package com.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 车位分配与变更日志实体
 */
@Data
@TableName("parking_allocation_log")
public class ParkingAllocationLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long spaceId;
    private Long zoneId;
    private String actionType;
    private Long beforeOwnerId;
    private Long afterOwnerId;
    private Long beforeVehicleId;
    private Long afterVehicleId;
    private String beforeStatus;
    private String afterStatus;
    private Long applicationId;
    private Long operatorId;
    private String remark;
    private LocalDateTime createdAt;
}
