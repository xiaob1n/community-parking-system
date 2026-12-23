package com.parking.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.parking.common.AuthContext;
import com.parking.common.Result;
import com.parking.entity.ParkingAllocationLog;
import com.parking.entity.ParkingSpace;
import com.parking.entity.ParkingZone;
import com.parking.entity.SysUser;
import com.parking.entity.Vehicle;
import com.parking.mapper.ParkingAllocationLogMapper;
import com.parking.mapper.ParkingSpaceMapper;
import com.parking.mapper.ParkingZoneMapper;
import com.parking.mapper.SysUserMapper;
import com.parking.mapper.VehicleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 车位分配与变更日志查询接口（仅管理员，支持分页与按页批量回填）
 */
@RestController
@RequestMapping("/api/logs")
@RequiredArgsConstructor
public class LogController {
    private final ParkingAllocationLogMapper logMapper;
    private final ParkingSpaceMapper spaceMapper;
    private final ParkingZoneMapper zoneMapper;
    private final SysUserMapper userMapper;
    private final VehicleMapper vehicleMapper;

    @GetMapping
    public Result<Map<String, Object>> list(@RequestParam(required = false) String actionType,
                                            @RequestParam(required = false) Long spaceId,
                                            @RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size) {
        AuthContext.requireAdmin();
        LambdaQueryWrapper<ParkingAllocationLog> qw = new LambdaQueryWrapper<ParkingAllocationLog>()
                .orderByDesc(ParkingAllocationLog::getId);
        if (actionType != null && !actionType.isBlank()) qw.eq(ParkingAllocationLog::getActionType, actionType);
        if (spaceId != null) qw.eq(ParkingAllocationLog::getSpaceId, spaceId);

        Page<ParkingAllocationLog> p = logMapper.selectPage(new Page<>(page, Math.min(size, 100)), qw);
        List<ParkingAllocationLog> logs = p.getRecords();

        Set<Long> spaceIds = new HashSet<>();
        Set<Long> zoneIds = new HashSet<>();
        Set<Long> userIds = new HashSet<>();
        Set<Long> vehicleIds = new HashSet<>();
        for (ParkingAllocationLog l : logs) {
            if (l.getSpaceId() != null) spaceIds.add(l.getSpaceId());
            if (l.getZoneId() != null) zoneIds.add(l.getZoneId());
            if (l.getBeforeOwnerId() != null) userIds.add(l.getBeforeOwnerId());
            if (l.getAfterOwnerId() != null) userIds.add(l.getAfterOwnerId());
            if (l.getOperatorId() != null) userIds.add(l.getOperatorId());
            if (l.getBeforeVehicleId() != null) vehicleIds.add(l.getBeforeVehicleId());
            if (l.getAfterVehicleId() != null) vehicleIds.add(l.getAfterVehicleId());
        }

        Map<Long, ParkingSpace> spaceMap = spaceIds.isEmpty() ? Map.of() : spaceMapper.selectBatchIds(spaceIds).stream()
                .collect(Collectors.toMap(ParkingSpace::getId, s -> s, (a, b) -> a));
        Map<Long, ParkingZone> zoneMap = zoneIds.isEmpty() ? Map.of() : zoneMapper.selectBatchIds(zoneIds).stream()
                .collect(Collectors.toMap(ParkingZone::getId, z -> z, (a, b) -> a));
        Map<Long, SysUser> userMap = userIds.isEmpty() ? Map.of() : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u, (a, b) -> a));
        Map<Long, Vehicle> vehicleMap = vehicleIds.isEmpty() ? Map.of() : vehicleMapper.selectBatchIds(vehicleIds).stream()
                .collect(Collectors.toMap(Vehicle::getId, v -> v, (a, b) -> a));

        List<Map<String, Object>> rows = new ArrayList<>();
        for (ParkingAllocationLog l : logs) {
            ParkingSpace s = spaceMap.get(l.getSpaceId());
            ParkingZone z = zoneMap.get(l.getZoneId());
            SysUser bo = l.getBeforeOwnerId() == null ? null : userMap.get(l.getBeforeOwnerId());
            SysUser ao = l.getAfterOwnerId() == null ? null : userMap.get(l.getAfterOwnerId());
            SysUser op = userMap.get(l.getOperatorId());
            Vehicle bv = l.getBeforeVehicleId() == null ? null : vehicleMap.get(l.getBeforeVehicleId());
            Vehicle av = l.getAfterVehicleId() == null ? null : vehicleMap.get(l.getAfterVehicleId());

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", l.getId());
            m.put("spaceId", l.getSpaceId());
            m.put("spaceNo", s == null ? "" : s.getSpaceNo());
            m.put("zoneName", z == null ? "" : z.getZoneName());
            m.put("actionType", l.getActionType());
            m.put("beforeOwnerName", bo == null ? null : bo.getRealName());
            m.put("afterOwnerName", ao == null ? null : ao.getRealName());
            m.put("beforePlateNo", bv == null ? null : bv.getPlateNo());
            m.put("afterPlateNo", av == null ? null : av.getPlateNo());
            m.put("beforeStatus", l.getBeforeStatus());
            m.put("afterStatus", l.getAfterStatus());
            m.put("operatorName", op == null ? "" : op.getRealName());
            m.put("remark", l.getRemark());
            m.put("createdAt", l.getCreatedAt());
            rows.add(m);
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("records", rows);
        res.put("total", p.getTotal());
        res.put("page", p.getCurrent());
        res.put("size", p.getSize());
        return Result.ok(res);
    }
}
