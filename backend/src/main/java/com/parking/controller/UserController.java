package com.parking.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.parking.common.AuthContext;
import com.parking.common.BizException;
import com.parking.common.PasswordUtil;
import com.parking.common.Result;
import com.parking.entity.SysUser;
import com.parking.mapper.SysUserMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 业主账号管理接口（仅管理员，支持分页）
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {
    private final SysUserMapper userMapper;

    @GetMapping
    public Result<Map<String, Object>> list(@RequestParam(required = false) String keyword,
                                            @RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size) {
        AuthContext.requireAdmin();
        LambdaQueryWrapper<SysUser> qw = new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRole, "OWNER")
                .orderByAsc(SysUser::getId);
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(SysUser::getUsername, keyword)
                    .or().like(SysUser::getRealName, keyword)
                    .or().like(SysUser::getPhone, keyword));
        }
        Page<SysUser> p = userMapper.selectPage(new Page<>(page, Math.min(size, 100)), qw);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("records", p.getRecords());
        res.put("total", p.getTotal());
        res.put("page", p.getCurrent());
        res.put("size", p.getSize());
        return Result.ok(res);
    }

    @PostMapping
    public Result<SysUser> create(@Valid @RequestBody CreateOwnerReq req) {
        AuthContext.requireAdmin();
        SysUser user = new SysUser();
        user.setUsername(req.getUsername().trim());
        String rawPwd = (req.getPassword() == null || req.getPassword().isBlank()) ? "123456" : req.getPassword();
        user.setPassword(PasswordUtil.hash(rawPwd));
        user.setRealName(req.getRealName().trim());
        user.setPhone(req.getPhone().trim());
        user.setRole("OWNER");
        user.setBuildingNo(req.getBuildingNo());
        user.setRoomNo(req.getRoomNo());
        user.setStatus(1);
        userMapper.insert(user);
        return Result.ok(user);
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestBody StatusReq req) {
        AuthContext.requireAdmin();
        SysUser user = userMapper.selectById(id);
        if (user == null || !"OWNER".equals(user.getRole())) {
            throw new BizException("业主账号不存在");
        }
        user.setStatus(req.getStatus());
        userMapper.updateById(user);
        return Result.ok();
    }

    @PutMapping("/{id}")
    public Result<SysUser> update(@PathVariable Long id, @RequestBody UpdateOwnerReq req) {
        AuthContext.requireAdmin();
        SysUser user = userMapper.selectById(id);
        if (user == null || !"OWNER".equals(user.getRole())) {
            throw new BizException("业主账号不存在");
        }
        if (req.getRealName() != null) user.setRealName(req.getRealName().trim());
        if (req.getPhone() != null) user.setPhone(req.getPhone().trim());
        user.setBuildingNo(req.getBuildingNo());
        user.setRoomNo(req.getRoomNo());
        if (req.getPassword() != null && !req.getPassword().isBlank()) {
            user.setPassword(PasswordUtil.hash(req.getPassword()));
        }
        userMapper.updateById(user);
        return Result.ok(user);
    }

    @Data
    public static class CreateOwnerReq {
        @NotBlank(message = "账号不能为空")
        private String username;
        private String password;
        @NotBlank(message = "姓名不能为空")
        private String realName;
        @NotBlank(message = "手机号不能为空")
        private String phone;
        private String buildingNo;
        private String roomNo;
    }

    @Data
    public static class UpdateOwnerReq {
        private String realName;
        private String phone;
        private String buildingNo;
        private String roomNo;
        private String password;
    }

    @Data
    public static class StatusReq {
        private Integer status;
    }
}
