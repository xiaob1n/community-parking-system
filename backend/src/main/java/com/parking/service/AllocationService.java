package com.parking.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.parking.common.BizException;
import com.parking.entity.ParkingAllocationLog;
import com.parking.entity.ParkingApplication;
import com.parking.entity.ParkingSpace;
import com.parking.entity.SysUser;
import com.parking.entity.Vehicle;
import com.parking.mapper.ParkingAllocationLogMapper;
import com.parking.mapper.ParkingApplicationMapper;
import com.parking.mapper.ParkingSpaceMapper;
import com.parking.mapper.SysUserMapper;
import com.parking.mapper.VehicleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 车位分配、释放、状态变更与申请审批核心事务服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AllocationService {
    private final ParkingSpaceMapper spaceMapper;
    private final ParkingApplicationMapper applicationMapper;
    private final ParkingAllocationLogMapper logMapper;
    private final SysUserMapper userMapper;
    private final VehicleMapper vehicleMapper;

    @Transactional(rollbackFor = Exception.class)
    public void assignSpace(Long spaceId, Long ownerId, Long vehicleId, Long operatorId, Long applicationId, String remark) {
        ParkingSpace space = requireSpace(spaceId);
        if ("MAINTENANCE".equals(space.getStatus())) {
            throw new BizException("该车位正在维修禁用中，无法分配");
        }
        SysUser owner = userMapper.selectById(ownerId);
        if (owner == null || !"OWNER".equals(owner.getRole())) {
            throw new BizException("目标业主不存在");
        }
        Vehicle vehicle = vehicleMapper.selectById(vehicleId);
        if (vehicle == null || !ownerId.equals(vehicle.getOwnerId())) {
            throw new BizException("所选车辆不存在或不属于该业主");
        }

        Long beforeOwnerId = space.getOwnerId();
        Long beforeVehicleId = space.getVehicleId();
        String beforeStatus = space.getStatus();

        spaceMapper.update(null, new LambdaUpdateWrapper<ParkingSpace>()
                .eq(ParkingSpace::getId, spaceId)
                .set(ParkingSpace::getOwnerId, ownerId)
                .set(ParkingSpace::getVehicleId, vehicleId)
                .set(ParkingSpace::getStatus, "OCCUPIED"));

        String actionType = (beforeOwnerId == null) ? "ASSIGN" : "DIRECT_UPDATE";
        writeLog(spaceId, space.getZoneId(), actionType,
                beforeOwnerId, ownerId, beforeVehicleId, vehicleId,
                beforeStatus, "OCCUPIED", applicationId, operatorId, remark);
    }

    @Transactional(rollbackFor = Exception.class)
    public void releaseSpace(Long spaceId, Long operatorId, Long applicationId, String remark) {
        ParkingSpace space = requireSpace(spaceId);
        Long beforeOwnerId = space.getOwnerId();
        Long beforeVehicleId = space.getVehicleId();
        String beforeStatus = space.getStatus();

        spaceMapper.update(null, new LambdaUpdateWrapper<ParkingSpace>()
                .eq(ParkingSpace::getId, spaceId)
                .set(ParkingSpace::getOwnerId, null)
                .set(ParkingSpace::getVehicleId, null)
                .set(ParkingSpace::getStatus, "AVAILABLE"));

        writeLog(spaceId, space.getZoneId(), "RELEASE",
                beforeOwnerId, null, beforeVehicleId, null,
                beforeStatus, "AVAILABLE", applicationId, operatorId, remark);
    }

    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long spaceId, String targetStatus, Long operatorId, String remark) {
        ParkingSpace space = requireSpace(spaceId);
        if ("OCCUPIED".equals(space.getStatus()) && "MAINTENANCE".equals(targetStatus)) {
            throw new BizException("车位已分配给业主，请先释放后再设为维修状态");
        }
        String beforeStatus = space.getStatus();
        spaceMapper.update(null, new LambdaUpdateWrapper<ParkingSpace>()
                .eq(ParkingSpace::getId, spaceId)
                .set(ParkingSpace::getStatus, targetStatus));

        writeLog(spaceId, space.getZoneId(), "STATUS_CHANGE",
                space.getOwnerId(), space.getOwnerId(), space.getVehicleId(), space.getVehicleId(),
                beforeStatus, targetStatus, null, operatorId, remark);
    }

    @Transactional(rollbackFor = Exception.class)
    public void approveApplication(Long applicationId, Long assignedSpaceId, String reviewRemark, Long reviewerId) {
        ParkingApplication app = applicationMapper.selectById(applicationId);
        if (app == null) {
            throw new BizException("申请记录不存在");
        }
        if (!"PENDING".equals(app.getStatus())) {
            throw new BizException("该申请已处理，无法重复审批");
        }

        String defaultRemark = (reviewRemark == null || reviewRemark.isBlank()) ? "审批通过" : reviewRemark;

        switch (app.getApplyType()) {
            case "NEW_SPACE" -> {
                Long finalSpaceId = assignedSpaceId != null ? assignedSpaceId : app.getTargetSpaceId();
                if (finalSpaceId == null) {
                    throw new BizException("新申请车位审批通过时必须指派一个空闲车位");
                }
                ParkingSpace space = requireSpace(finalSpaceId);
                if (!"AVAILABLE".equals(space.getStatus())) {
                    throw new BizException("所指派的车位当前不是空闲状态");
                }
                assignSpace(finalSpaceId, app.getOwnerId(), app.getNewVehicleId(), reviewerId, app.getId(),
                        "审批通过 " + app.getApplicationNo() + "：" + defaultRemark);
                app.setTargetSpaceId(finalSpaceId);
            }
            case "CHANGE_VEHICLE" -> {
                ParkingSpace space = requireSpace(app.getTargetSpaceId());
                if (!app.getOwnerId().equals(space.getOwnerId())) {
                    throw new BizException("目标车位当前不属于该业主，无法换车");
                }
                Vehicle newVehicle = vehicleMapper.selectById(app.getNewVehicleId());
                if (newVehicle == null || !app.getOwnerId().equals(newVehicle.getOwnerId())) {
                    throw new BizException("新绑定车辆不存在或不属于该业主");
                }
                Long beforeVehicleId = space.getVehicleId();
                spaceMapper.update(null, new LambdaUpdateWrapper<ParkingSpace>()
                        .eq(ParkingSpace::getId, space.getId())
                        .set(ParkingSpace::getVehicleId, app.getNewVehicleId()));
                writeLog(space.getId(), space.getZoneId(), "CHANGE_VEHICLE",
                        space.getOwnerId(), space.getOwnerId(), beforeVehicleId, app.getNewVehicleId(),
                        space.getStatus(), space.getStatus(), app.getId(), reviewerId,
                        "审批通过换车 " + app.getApplicationNo() + "：" + defaultRemark);
            }
            case "RELEASE_SPACE" -> {
                ParkingSpace space = requireSpace(app.getTargetSpaceId());
                if (!app.getOwnerId().equals(space.getOwnerId())) {
                    throw new BizException("目标车位当前不属于该业主，无法退位");
                }
                releaseSpace(space.getId(), reviewerId, app.getId(),
                        "审批通过退位 " + app.getApplicationNo() + "：" + defaultRemark);
            }
            default -> throw new BizException("未知的申请类型");
        }

        app.setStatus("APPROVED");
        app.setReviewerId(reviewerId);
        app.setReviewRemark(defaultRemark);
        app.setReviewedAt(LocalDateTime.now());
        applicationMapper.updateById(app);
    }

    @Transactional(rollbackFor = Exception.class)
    public void rejectApplication(Long applicationId, String reviewRemark, Long reviewerId) {
        ParkingApplication app = applicationMapper.selectById(applicationId);
        if (app == null) {
            throw new BizException("申请记录不存在");
        }
        if (!"PENDING".equals(app.getStatus())) {
            throw new BizException("该申请已处理，无法驳回");
        }
        app.setStatus("REJECTED");
        app.setReviewerId(reviewerId);
        app.setReviewRemark((reviewRemark == null || reviewRemark.isBlank()) ? "审批驳回" : reviewRemark);
        app.setReviewedAt(LocalDateTime.now());
        applicationMapper.updateById(app);
    }

    private ParkingSpace requireSpace(Long spaceId) {
        ParkingSpace space = spaceMapper.selectById(spaceId);
        if (space == null) {
            throw new BizException("车位不存在");
        }
        return space;
    }

    private void writeLog(Long spaceId, Long zoneId, String actionType,
                          Long beforeOwnerId, Long afterOwnerId,
                          Long beforeVehicleId, Long afterVehicleId,
                          String beforeStatus, String afterStatus,
                          Long applicationId, Long operatorId, String remark) {
        ParkingAllocationLog logEntity = new ParkingAllocationLog();
        logEntity.setSpaceId(spaceId);
        logEntity.setZoneId(zoneId);
        logEntity.setActionType(actionType);
        logEntity.setBeforeOwnerId(beforeOwnerId);
        logEntity.setAfterOwnerId(afterOwnerId);
        logEntity.setBeforeVehicleId(beforeVehicleId);
        logEntity.setAfterVehicleId(afterVehicleId);
        logEntity.setBeforeStatus(beforeStatus);
        logEntity.setAfterStatus(afterStatus);
        logEntity.setApplicationId(applicationId);
        logEntity.setOperatorId(operatorId);
        logEntity.setRemark(remark);
        logMapper.insert(logEntity);
        log.info("车位变更记录: action={}, spaceId={}, owner={}->{}, vehicle={}->{}, status={}->{}, operatorId={}",
                actionType, spaceId, beforeOwnerId, afterOwnerId, beforeVehicleId, afterVehicleId,
                beforeStatus, afterStatus, operatorId);
    }
}
