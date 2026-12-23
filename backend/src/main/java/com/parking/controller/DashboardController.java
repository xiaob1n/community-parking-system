package com.parking.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.parking.common.AuthContext;
import com.parking.common.Result;
import com.parking.entity.ParkingApplication;
import com.parking.entity.ParkingSpace;
import com.parking.entity.ParkingZone;
import com.parking.entity.SysUser;
import com.parking.entity.Vehicle;
import com.parking.mapper.ParkingApplicationMapper;
import com.parking.mapper.ParkingSpaceMapper;
import com.parking.mapper.ParkingZoneMapper;
import com.parking.mapper.SysUserMapper;
import com.parking.mapper.VehicleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理员数据概览看板与报表导出接口
 */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {
    private final ParkingSpaceMapper spaceMapper;
    private final ParkingZoneMapper zoneMapper;
    private final SysUserMapper userMapper;
    private final VehicleMapper vehicleMapper;
    private final ParkingApplicationMapper applicationMapper;
    private final JdbcTemplate jdbcTemplate;

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        AuthContext.requireAdmin();
        List<ParkingSpace> spaces = spaceMapper.selectList(null);
        List<ParkingZone> zones = zoneMapper.selectList(new LambdaQueryWrapper<ParkingZone>()
                .orderByAsc(ParkingZone::getId));

        long total = spaces.size();
        long available = spaces.stream().filter(s -> "AVAILABLE".equals(s.getStatus())).count();
        long occupied = spaces.stream().filter(s -> "OCCUPIED".equals(s.getStatus())).count();
        long maintenance = spaces.stream().filter(s -> "MAINTENANCE".equals(s.getStatus())).count();
        long ownerCount = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getRole, "OWNER"));
        long vehicleCount = vehicleMapper.selectCount(null);
        long pendingAppCount = applicationMapper.selectCount(new LambdaQueryWrapper<ParkingApplication>()
                .eq(ParkingApplication::getStatus, "PENDING"));

        List<Map<String, Object>> zoneStats = new ArrayList<>();
        for (ParkingZone z : zones) {
            List<ParkingSpace> zSpaces = spaces.stream().filter(s -> z.getId().equals(s.getZoneId())).toList();
            long zTotal = zSpaces.size();
            long zOccupied = zSpaces.stream().filter(s -> "OCCUPIED".equals(s.getStatus())).count();
            long zAvailable = zSpaces.stream().filter(s -> "AVAILABLE".equals(s.getStatus())).count();
            long zMaint = zSpaces.stream().filter(s -> "MAINTENANCE".equals(s.getStatus())).count();
            double rate = zTotal == 0 ? 0.0 : Math.round((zOccupied * 1000.0) / zTotal) / 10.0;

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("zoneId", z.getId());
            item.put("zoneCode", z.getZoneCode());
            item.put("zoneName", z.getZoneName());
            item.put("locationType", z.getLocationType());
            item.put("total", zTotal);
            item.put("occupied", zOccupied);
            item.put("available", zAvailable);
            item.put("maintenance", zMaint);
            item.put("occupancyRate", rate);
            zoneStats.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalSpaces", total);
        result.put("availableSpaces", available);
        result.put("occupiedSpaces", occupied);
        result.put("maintenanceSpaces", maintenance);
        result.put("ownerCount", ownerCount);
        result.put("vehicleCount", vehicleCount);
        result.put("pendingApplications", pendingAppCount);
        result.put("zoneStats", zoneStats);
        return Result.ok(result);
    }

    /**
     * 调用数据库存储过程 p_zone_occupancy_report 并导出 UTF-8 CSV 统计报表
     */
    @GetMapping("/report/csv")
    public ResponseEntity<byte[]> exportZoneReportCsv() {
        AuthContext.requireAdmin();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("CALL p_zone_occupancy_report()");
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("区域编码,区域名称,位置类型,车位总数,已分配数,空闲数,维修中,占用率(%)\n");
        for (Map<String, Object> r : rows) {
            sb.append(r.get("区域编码")).append(',')
              .append(r.get("区域名称")).append(',')
              .append(r.get("位置类型")).append(',')
              .append(r.get("车位总数")).append(',')
              .append(r.get("已分配数")).append(',')
              .append(r.get("空闲数")).append(',')
              .append(r.get("维修中")).append(',')
              .append(r.get("占用率(%)")).append('\n');
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=zone_occupancy_report.csv")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(sb.toString().getBytes(StandardCharsets.UTF_8));
    }
}
