package com.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 车位申请与变更审批实体
 */
@Data
@TableName("parking_application")
public class ParkingApplication {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String applicationNo;
    private Long ownerId;
    private String applyType;
    private Long targetSpaceId;
    private Long oldVehicleId;
    private Long newVehicleId;
    private String applyReason;
    private String status;
    private Long reviewerId;
    private String reviewRemark;
    private LocalDateTime reviewedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
