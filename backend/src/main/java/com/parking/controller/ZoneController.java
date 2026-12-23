package com.parking.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.parking.common.AuthContext;
import com.parking.common.BizException;
import com.parking.common.Result;
import com.parking.entity.ParkingSpace;
import com.parking.entity.ParkingZone;
import com.parking.mapper.ParkingSpaceMapper;
import com.parking.mapper.ParkingZoneMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 停车区域管理接口
 */
@RestController
@RequestMapping("/api/zones")
@RequiredArgsConstructor
public class ZoneController {
    private final ParkingZoneMapper zoneMapper;
    private final ParkingSpaceMapper spaceMapper;

    @GetMapping
    public Result<List<ParkingZone>> list(@RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<ParkingZone> qw = new LambdaQueryWrapper<ParkingZone>()
                .orderByAsc(ParkingZone::getId);
        if (status != null) {
            qw.eq(ParkingZone::getStatus, status);
        }
        return Result.ok(zoneMapper.selectList(qw));
    }

    @PostMapping
    public Result<ParkingZone> create(@Valid @RequestBody ZoneReq req) {
        AuthContext.requireAdmin();
        ParkingZone zone = new ParkingZone();
        zone.setZoneCode(req.getZoneCode().trim());
        zone.setZoneName(req.getZoneName().trim());
        zone.setLocationType(req.getLocationType() == null ? "UNDERGROUND" : req.getLocationType());
        zone.setDescription(req.getDescription());
        zone.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        zoneMapper.insert(zone);
        return Result.ok(zone);
    }

    @PutMapping("/{id}")
    public Result<ParkingZone> update(@PathVariable Long id, @Valid @RequestBody ZoneReq req) {
        AuthContext.requireAdmin();
        ParkingZone zone = zoneMapper.selectById(id);
        if (zone == null) {
            throw new BizException("区域不存在");
        }
        zone.setZoneCode(req.getZoneCode().trim());
        zone.setZoneName(req.getZoneName().trim());
        zone.setLocationType(req.getLocationType());
        zone.setDescription(req.getDescription());
        if (req.getStatus() != null) zone.setStatus(req.getStatus());
        zoneMapper.updateById(zone);
        return Result.ok(zone);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        AuthContext.requireAdmin();
        long count = spaceMapper.selectCount(new LambdaQueryWrapper<ParkingSpace>()
                .eq(ParkingSpace::getZoneId, id));
        if (count > 0) {
            throw new BizException("该区域下仍存在车位，无法删除");
        }
        zoneMapper.deleteById(id);
        return Result.ok();
    }

    @Data
    public static class ZoneReq {
        @NotBlank(message = "区域编码不能为空")
        private String zoneCode;
        @NotBlank(message = "区域名称不能为空")
        private String zoneName;
        private String locationType;
        private String description;
        private Integer status;
    }
}
