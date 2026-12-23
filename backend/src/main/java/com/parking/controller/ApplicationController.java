package com.parking.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.parking.common.AuthContext;
import com.parking.common.BizException;
import com.parking.common.Result;
import com.parking.entity.ParkingApplication;
import com.parking.entity.ParkingSpace;
import com.parking.entity.SysUser;
import com.parking.entity.Vehicle;
import com.parking.mapper.ParkingApplicationMapper;
import com.parking.mapper.ParkingSpaceMapper;
import com.parking.mapper.SysUserMapper;
import com.parking.mapper.VehicleMapper;
import com.parking.service.AllocationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 车位申请与变更审批接口（支持分页与按页批量回填）
 */
@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationController {
    private final ParkingApplicationMapper applicationMapper;
    private final ParkingSpaceMapper spaceMapper;
    private final SysUserMapper userMapper;
    private final VehicleMapper vehicleMapper;
    private final AllocationService allocationService;

    @GetMapping
    public Result<Map<String, Object>> list(@RequestParam(required = false) String status,
                                            @RequestParam(required = false) String applyType,
                                            @RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size) {
        LambdaQueryWrapper<ParkingApplication> qw = new LambdaQueryWrapper<ParkingApplication>()
                .orderByDesc(ParkingApplication::getId);
        if (!AuthContext.isAdmin()) {
            qw.eq(ParkingApplication::getOwnerId, AuthContext.getUserId());
        }
        if (status != null && !status.isBlank()) qw.eq(ParkingApplication::getStatus, status);
        if (applyType != null && !applyType.isBlank()) qw.eq(ParkingApplication::getApplyType, applyType);

        Page<ParkingApplication> p = applicationMapper.selectPage(new Page<>(page, Math.min(size, 100)), qw);
        List<ParkingApplication> list = p.getRecords();

        Set<Long> userIds = new HashSet<>();
        Set<Long> spaceIds = new HashSet<>();
        Set<Long> vehicleIds = new HashSet<>();
        for (ParkingApplication a : list) {
            if (a.getOwnerId() != null) userIds.add(a.getOwnerId());
            if (a.getReviewerId() != null) userIds.add(a.getReviewerId());
            if (a.getTargetSpaceId() != null) spaceIds.add(a.getTargetSpaceId());
            if (a.getOldVehicleId() != null) vehicleIds.add(a.getOldVehicleId());
            if (a.getNewVehicleId() != null) vehicleIds.add(a.getNewVehicleId());
        }

        Map<Long, SysUser> userMap = userIds.isEmpty() ? Map.of() : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u, (a, b) -> a));
        Map<Long, ParkingSpace> spaceMap = spaceIds.isEmpty() ? Map.of() : spaceMapper.selectBatchIds(spaceIds).stream()
                .collect(Collectors.toMap(ParkingSpace::getId, s -> s, (a, b) -> a));
        Map<Long, Vehicle> vehicleMap = vehicleIds.isEmpty() ? Map.of() : vehicleMapper.selectBatchIds(vehicleIds).stream()
                .collect(Collectors.toMap(Vehicle::getId, v -> v, (a, b) -> a));

        List<Map<String, Object>> rows = new ArrayList<>();
        for (ParkingApplication a : list) {
            SysUser owner = userMap.get(a.getOwnerId());
            SysUser reviewer = a.getReviewerId() == null ? null : userMap.get(a.getReviewerId());
            ParkingSpace space = a.getTargetSpaceId() == null ? null : spaceMap.get(a.getTargetSpaceId());
            Vehicle oldV = a.getOldVehicleId() == null ? null : vehicleMap.get(a.getOldVehicleId());
            Vehicle newV = a.getNewVehicleId() == null ? null : vehicleMap.get(a.getNewVehicleId());

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("applicationNo", a.getApplicationNo());
            m.put("ownerId", a.getOwnerId());
            m.put("ownerName", owner == null ? "" : owner.getRealName());
            m.put("applyType", a.getApplyType());
            m.put("targetSpaceId", a.getTargetSpaceId());
            m.put("targetSpaceNo", space == null ? null : space.getSpaceNo());
            m.put("oldVehicleId", a.getOldVehicleId());
            m.put("oldPlateNo", oldV == null ? null : oldV.getPlateNo());
            m.put("newVehicleId", a.getNewVehicleId());
            m.put("newPlateNo", newV == null ? null : newV.getPlateNo());
            m.put("applyReason", a.getApplyReason());
            m.put("status", a.getStatus());
            m.put("reviewerName", reviewer == null ? null : reviewer.getRealName());
            m.put("reviewRemark", a.getReviewRemark());
            m.put("reviewedAt", a.getReviewedAt());
            m.put("createdAt", a.getCreatedAt());
            rows.add(m);
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("records", rows);
        res.put("total", p.getTotal());
        res.put("page", p.getCurrent());
        res.put("size", p.getSize());
        return Result.ok(res);
    }

    @PostMapping
    public Result<ParkingApplication> create(@Valid @RequestBody CreateReq req) {
        Long ownerId = AuthContext.getUserId();
        ParkingApplication app = new ParkingApplication();
        app.setApplicationNo("APP" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + ThreadLocalRandom.current().nextInt(100, 999));
        app.setOwnerId(ownerId);
        app.setApplyType(req.getApplyType());
        app.setApplyReason(req.getApplyReason());
        app.setStatus("PENDING");

        switch (req.getApplyType()) {
            case "NEW_SPACE" -> {
                if (req.getNewVehicleId() == null) {
                    throw new BizException("请选择要绑定的车辆");
                }
                Vehicle v = requireMyVehicle(req.getNewVehicleId(), ownerId);
                app.setNewVehicleId(v.getId());
                if (req.getTargetSpaceId() != null) {
                    ParkingSpace space = spaceMapper.selectById(req.getTargetSpaceId());
                    if (space == null || !"AVAILABLE".equals(space.getStatus())) {
                        throw new BizException("所选意向车位当前不可用");
                    }
                    app.setTargetSpaceId(space.getId());
                }
            }
            case "CHANGE_VEHICLE" -> {
                if (req.getTargetSpaceId() == null || req.getNewVehicleId() == null) {
                    throw new BizException("请选择目标车位和新车辆");
                }
                ParkingSpace space = requireMySpace(req.getTargetSpaceId(), ownerId);
                Vehicle newV = requireMyVehicle(req.getNewVehicleId(), ownerId);
                app.setTargetSpaceId(space.getId());
                app.setOldVehicleId(space.getVehicleId());
                app.setNewVehicleId(newV.getId());
            }
            case "RELEASE_SPACE" -> {
                if (req.getTargetSpaceId() == null) {
                    throw new BizException("请选择要退出的车位");
                }
                ParkingSpace space = requireMySpace(req.getTargetSpaceId(), ownerId);
                app.setTargetSpaceId(space.getId());
                app.setOldVehicleId(space.getVehicleId());
            }
            default -> throw new BizException("不支持的申请类型");
        }
        applicationMapper.insert(app);
        return Result.ok(app);
    }

    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        ParkingApplication app = applicationMapper.selectById(id);
        if (app == null) {
            throw new BizException("申请不存在");
        }
        if (!AuthContext.isAdmin() && !app.getOwnerId().equals(AuthContext.getUserId())) {
            throw new BizException(403, "无权撤回他人申请");
        }
        if (!"PENDING".equals(app.getStatus())) {
            throw new BizException("仅待审批状态可撤回");
        }
        app.setStatus("CANCELLED");
        applicationMapper.updateById(app);
        return Result.ok();
    }

    @PostMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Long id, @RequestBody(required = false) ReviewReq req) {
        AuthContext.requireAdmin();
        Long assignedSpaceId = req == null ? null : req.getAssignedSpaceId();
        String remark = req == null ? null : req.getReviewRemark();
        allocationService.approveApplication(id, assignedSpaceId, remark, AuthContext.getUserId());
        return Result.ok();
    }

    @PostMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id, @RequestBody(required = false) ReviewReq req) {
        AuthContext.requireAdmin();
        String remark = req == null ? null : req.getReviewRemark();
        allocationService.rejectApplication(id, remark, AuthContext.getUserId());
        return Result.ok();
    }

    private Vehicle requireMyVehicle(Long vehicleId, Long ownerId) {
        Vehicle v = vehicleMapper.selectById(vehicleId);
        if (v == null || !ownerId.equals(v.getOwnerId())) {
            throw new BizException("车辆不存在或不属于当前业主");
        }
        return v;
    }

    private ParkingSpace requireMySpace(Long spaceId, Long ownerId) {
        ParkingSpace s = spaceMapper.selectById(spaceId);
        if (s == null || !ownerId.equals(s.getOwnerId())) {
            throw new BizException("车位不存在或不属于当前业主");
        }
        return s;
    }

    @Data
    public static class CreateReq {
        @NotBlank(message = "请选择申请类型")
        private String applyType;
        private Long targetSpaceId;
        private Long newVehicleId;
        private String applyReason;
    }

    @Data
    public static class ReviewReq {
        private Long assignedSpaceId;
        private String reviewRemark;
    }
}
