package com.parking.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.parking.common.AuthContext;
import com.parking.common.BizException;
import com.parking.common.Result;
import com.parking.entity.ParkingSpace;
import com.parking.entity.SysUser;
import com.parking.entity.Vehicle;
import com.parking.mapper.ParkingSpaceMapper;
import com.parking.mapper.SysUserMapper;
import com.parking.mapper.VehicleMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 车辆管理接口（支持分页，仅按当前页批量回填业主信息）
 */
@RestController
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
public class VehicleController {
    private final VehicleMapper vehicleMapper;
    private final SysUserMapper userMapper;
    private final ParkingSpaceMapper spaceMapper;

    @GetMapping
    public Result<Map<String, Object>> list(@RequestParam(required = false) Long ownerId,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size) {
        LambdaQueryWrapper<Vehicle> qw = new LambdaQueryWrapper<Vehicle>().orderByAsc(Vehicle::getId);
        if (AuthContext.isAdmin()) {
            if (ownerId != null) qw.eq(Vehicle::getOwnerId, ownerId);
        } else {
            qw.eq(Vehicle::getOwnerId, AuthContext.getUserId());
        }
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(Vehicle::getPlateNo, keyword).or().like(Vehicle::getBrandModel, keyword));
        }
        Page<Vehicle> p = vehicleMapper.selectPage(new Page<>(page, Math.min(size, 100)), qw);
        List<Vehicle> vehicles = p.getRecords();

        Set<Long> ownerIds = vehicles.stream().map(Vehicle::getOwnerId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, SysUser> userMap = ownerIds.isEmpty() ? Map.of() : userMapper.selectBatchIds(ownerIds).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u, (a, b) -> a));

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Vehicle v : vehicles) {
            SysUser owner = userMap.get(v.getOwnerId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", v.getId());
            m.put("ownerId", v.getOwnerId());
            m.put("ownerName", owner == null ? "" : owner.getRealName());
            m.put("ownerPhone", owner == null ? "" : owner.getPhone());
            m.put("plateNo", v.getPlateNo());
            m.put("brandModel", v.getBrandModel());
            m.put("color", v.getColor());
            m.put("vehicleType", v.getVehicleType());
            m.put("remark", v.getRemark());
            m.put("createdAt", v.getCreatedAt());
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
    public Result<Vehicle> create(@Valid @RequestBody VehicleReq req) {
        Long targetOwnerId = AuthContext.isAdmin() && req.getOwnerId() != null
                ? req.getOwnerId() : AuthContext.getUserId();
        Vehicle v = new Vehicle();
        v.setOwnerId(targetOwnerId);
        v.setPlateNo(req.getPlateNo().trim().toUpperCase());
        v.setBrandModel(req.getBrandModel());
        v.setColor(req.getColor());
        v.setVehicleType(req.getVehicleType() == null ? "FUEL" : req.getVehicleType());
        v.setRemark(req.getRemark());
        vehicleMapper.insert(v);
        return Result.ok(v);
    }

    @PutMapping("/{id}")
    public Result<Vehicle> update(@PathVariable Long id, @Valid @RequestBody VehicleReq req) {
        Vehicle v = requireAccessible(id);
        v.setPlateNo(req.getPlateNo().trim().toUpperCase());
        v.setBrandModel(req.getBrandModel());
        v.setColor(req.getColor());
        if (req.getVehicleType() != null) v.setVehicleType(req.getVehicleType());
        v.setRemark(req.getRemark());
        vehicleMapper.updateById(v);
        return Result.ok(v);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        Vehicle v = requireAccessible(id);
        long bound = spaceMapper.selectCount(new LambdaQueryWrapper<ParkingSpace>()
                .eq(ParkingSpace::getVehicleId, v.getId()));
        if (bound > 0) {
            throw new BizException("该车辆当前已绑定车位，请先申请换车或退位后再删除");
        }
        vehicleMapper.deleteById(v.getId());
        return Result.ok();
    }

    private Vehicle requireAccessible(Long id) {
        Vehicle v = vehicleMapper.selectById(id);
        if (v == null) {
            throw new BizException("车辆不存在");
        }
        if (!AuthContext.isAdmin() && !v.getOwnerId().equals(AuthContext.getUserId())) {
            throw new BizException(403, "无权操作他人车辆");
        }
        return v;
    }

    @Data
    public static class VehicleReq {
        private Long ownerId;
        @NotBlank(message = "车牌号不能为空")
        private String plateNo;
        private String brandModel;
        private String color;
        private String vehicleType;
        private String remark;
    }
}
