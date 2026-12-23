package com.parking.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.parking.common.AuthContext;
import com.parking.common.BizException;
import com.parking.common.Result;
import com.parking.entity.ParkingSpace;
import com.parking.entity.ParkingZone;
import com.parking.entity.SysUser;
import com.parking.entity.Vehicle;
import com.parking.mapper.ParkingSpaceMapper;
import com.parking.mapper.ParkingZoneMapper;
import com.parking.mapper.SysUserMapper;
import com.parking.mapper.VehicleMapper;
import com.parking.service.AllocationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 停车位管理与分配接口（支持分页与按页批量关联回填）
 */
@RestController
@RequestMapping("/api/spaces")
@RequiredArgsConstructor
public class SpaceController {
    private final ParkingSpaceMapper spaceMapper;
    private final ParkingZoneMapper zoneMapper;
    private final SysUserMapper userMapper;
    private final VehicleMapper vehicleMapper;
    private final AllocationService allocationService;

    @GetMapping
    public Result<Map<String, Object>> list(@RequestParam(required = false) Long zoneId,
                                            @RequestParam(required = false) String status,
                                            @RequestParam(required = false) String spaceType,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size) {
        LambdaQueryWrapper<ParkingSpace> qw = new LambdaQueryWrapper<ParkingSpace>()
                .orderByAsc(ParkingSpace::getId);
        if (zoneId != null) qw.eq(ParkingSpace::getZoneId, zoneId);
        if (status != null && !status.isBlank()) qw.eq(ParkingSpace::getStatus, status);
        if (spaceType != null && !spaceType.isBlank()) qw.eq(ParkingSpace::getSpaceType, spaceType);
        if (keyword != null && !keyword.isBlank()) qw.like(ParkingSpace::getSpaceNo, keyword);
        Page<ParkingSpace> p = spaceMapper.selectPage(new Page<>(page, Math.min(size, 100)), qw);
        return Result.ok(pageResult(enrich(p.getRecords()), p));
    }

    @GetMapping("/mine")
    public Result<List<Map<String, Object>>> mine() {
        List<ParkingSpace> spaces = spaceMapper.selectList(new LambdaQueryWrapper<ParkingSpace>()
                .eq(ParkingSpace::getOwnerId, AuthContext.getUserId())
                .orderByAsc(ParkingSpace::getSpaceNo));
        return Result.ok(enrich(spaces));
    }

    @GetMapping("/available")
    public Result<Map<String, Object>> available(@RequestParam(required = false) Long zoneId,
                                                 @RequestParam(required = false) String keyword,
                                                 @RequestParam(defaultValue = "1") long page,
                                                 @RequestParam(defaultValue = "10") long size) {
        LambdaQueryWrapper<ParkingSpace> qw = new LambdaQueryWrapper<ParkingSpace>()
                .eq(ParkingSpace::getStatus, "AVAILABLE")
                .orderByAsc(ParkingSpace::getId);
        if (zoneId != null) qw.eq(ParkingSpace::getZoneId, zoneId);
        if (keyword != null && !keyword.isBlank()) qw.like(ParkingSpace::getSpaceNo, keyword);
        Page<ParkingSpace> p = spaceMapper.selectPage(new Page<>(page, Math.min(size, 100)), qw);
        return Result.ok(pageResult(enrich(p.getRecords()), p));
    }

    @PostMapping
    public Result<ParkingSpace> create(@Valid @RequestBody SpaceReq req) {
        AuthContext.requireAdmin();
        if (zoneMapper.selectById(req.getZoneId()) == null) {
            throw new BizException("所属区域不存在");
        }
        ParkingSpace s = new ParkingSpace();
        s.setSpaceNo(req.getSpaceNo().trim().toUpperCase());
        s.setZoneId(req.getZoneId());
        s.setSpaceType(req.getSpaceType() == null ? "NORMAL" : req.getSpaceType());
        s.setStatus("AVAILABLE");
        s.setRemark(req.getRemark());
        spaceMapper.insert(s);
        return Result.ok(s);
    }

    @PutMapping("/{id}")
    public Result<ParkingSpace> update(@PathVariable Long id, @Valid @RequestBody SpaceReq req) {
        AuthContext.requireAdmin();
        ParkingSpace s = spaceMapper.selectById(id);
        if (s == null) {
            throw new BizException("车位不存在");
        }
        s.setSpaceNo(req.getSpaceNo().trim().toUpperCase());
        s.setZoneId(req.getZoneId());
        if (req.getSpaceType() != null) s.setSpaceType(req.getSpaceType());
        s.setRemark(req.getRemark());
        spaceMapper.updateById(s);
        return Result.ok(s);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        AuthContext.requireAdmin();
        ParkingSpace s = spaceMapper.selectById(id);
        if (s == null) {
            throw new BizException("车位不存在");
        }
        if ("OCCUPIED".equals(s.getStatus())) {
            throw new BizException("车位当前已分配，请先释放后再删除");
        }
        spaceMapper.deleteById(id);
        return Result.ok();
    }

    @PostMapping("/{id}/assign")
    public Result<Void> assign(@PathVariable Long id, @Valid @RequestBody AssignReq req) {
        AuthContext.requireAdmin();
        String remark = (req.getRemark() == null || req.getRemark().isBlank()) ? "管理员手动分配/调整" : req.getRemark();
        allocationService.assignSpace(id, req.getOwnerId(), req.getVehicleId(), AuthContext.getUserId(), null, remark);
        return Result.ok();
    }

    @PostMapping("/{id}/release")
    public Result<Void> release(@PathVariable Long id, @RequestBody(required = false) RemarkReq req) {
        AuthContext.requireAdmin();
        String remark = (req == null || req.getRemark() == null || req.getRemark().isBlank()) ? "管理员手动释放" : req.getRemark();
        allocationService.releaseSpace(id, AuthContext.getUserId(), null, remark);
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @Valid @RequestBody StatusReq req) {
        AuthContext.requireAdmin();
        String remark = (req.getRemark() == null || req.getRemark().isBlank()) ? "管理员变更车位状态" : req.getRemark();
        allocationService.changeStatus(id, req.getStatus(), AuthContext.getUserId(), remark);
        return Result.ok();
    }

    private Map<String, Object> pageResult(List<Map<String, Object>> rows, Page<?> p) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("records", rows);
        res.put("total", p.getTotal());
        res.put("page", p.getCurrent());
        res.put("size", p.getSize());
        return res;
    }

    private List<Map<String, Object>> enrich(List<ParkingSpace> spaces) {
        if (spaces.isEmpty()) return List.of();
        Set<Long> zoneIds = spaces.stream().map(ParkingSpace::getZoneId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> ownerIds = spaces.stream().map(ParkingSpace::getOwnerId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> vehicleIds = spaces.stream().map(ParkingSpace::getVehicleId).filter(Objects::nonNull).collect(Collectors.toSet());

        Map<Long, ParkingZone> zoneMap = zoneIds.isEmpty() ? Map.of() : zoneMapper.selectBatchIds(zoneIds).stream()
                .collect(Collectors.toMap(ParkingZone::getId, z -> z, (a, b) -> a));
        Map<Long, SysUser> userMap = ownerIds.isEmpty() ? Map.of() : userMapper.selectBatchIds(ownerIds).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u, (a, b) -> a));
        Map<Long, Vehicle> vehicleMap = vehicleIds.isEmpty() ? Map.of() : vehicleMapper.selectBatchIds(vehicleIds).stream()
                .collect(Collectors.toMap(Vehicle::getId, v -> v, (a, b) -> a));

        List<Map<String, Object>> rows = new ArrayList<>();
        for (ParkingSpace s : spaces) {
            ParkingZone z = zoneMap.get(s.getZoneId());
            SysUser u = s.getOwnerId() == null ? null : userMap.get(s.getOwnerId());
            Vehicle v = s.getVehicleId() == null ? null : vehicleMap.get(s.getVehicleId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("spaceNo", s.getSpaceNo());
            m.put("zoneId", s.getZoneId());
            m.put("zoneName", z == null ? "" : z.getZoneName());
            m.put("zoneCode", z == null ? "" : z.getZoneCode());
            m.put("spaceType", s.getSpaceType());
            m.put("status", s.getStatus());
            m.put("ownerId", s.getOwnerId());
            m.put("ownerName", u == null ? null : u.getRealName());
            m.put("ownerPhone", u == null ? null : u.getPhone());
            m.put("vehicleId", s.getVehicleId());
            m.put("plateNo", v == null ? null : v.getPlateNo());
            m.put("remark", s.getRemark());
            m.put("updatedAt", s.getUpdatedAt());
            rows.add(m);
        }
        return rows;
    }

    @Data
    public static class SpaceReq {
        @NotBlank(message = "车位编号不能为空")
        private String spaceNo;
        @NotNull(message = "请选择所属区域")
        private Long zoneId;
        private String spaceType;
        private String remark;
    }

    @Data
    public static class AssignReq {
        @NotNull(message = "请选择业主")
        private Long ownerId;
        @NotNull(message = "请选择绑定车辆")
        private Long vehicleId;
        private String remark;
    }

    @Data
    public static class StatusReq {
        @NotBlank(message = "状态不能为空")
        private String status;
        private String remark;
    }

    @Data
    public static class RemarkReq {
        private String remark;
    }
}
