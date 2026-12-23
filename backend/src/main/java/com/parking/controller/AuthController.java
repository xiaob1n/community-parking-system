package com.parking.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.parking.common.AuthContext;
import com.parking.common.BizException;
import com.parking.common.JwtUtil;
import com.parking.common.PasswordUtil;
import com.parking.common.Result;
import com.parking.entity.SysUser;
import com.parking.mapper.SysUserMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 登录、业主自助注册与当前用户信息接口
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final SysUserMapper userMapper;
    private final JwtUtil jwtUtil;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody LoginReq req) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, req.getUsername().trim()));
        if (user == null || !PasswordUtil.matches(req.getPassword(), user.getPassword())) {
            throw new BizException("账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(403, "账号已被禁用，请联系物业管理员");
        }
        String token = jwtUtil.createToken(user.getId(), user.getUsername(), user.getRole());
        return Result.ok(Map.of("token", token, "user", user));
    }

    @PostMapping("/register")
    public Result<Map<String, Object>> register(@Valid @RequestBody RegisterReq req) {
        SysUser user = new SysUser();
        user.setUsername(req.getUsername().trim());
        user.setPassword(PasswordUtil.hash(req.getPassword()));
        user.setRealName(req.getRealName().trim());
        user.setPhone(req.getPhone().trim());
        user.setRole("OWNER");
        user.setBuildingNo(req.getBuildingNo());
        user.setRoomNo(req.getRoomNo());
        user.setStatus(1);
        userMapper.insert(user);
        String token = jwtUtil.createToken(user.getId(), user.getUsername(), user.getRole());
        return Result.ok(Map.of("token", token, "user", user));
    }

    @GetMapping("/me")
    public Result<SysUser> me() {
        SysUser user = userMapper.selectById(AuthContext.getUserId());
        if (user == null) {
            throw new BizException(401, "用户不存在");
        }
        return Result.ok(user);
    }

    @Data
    public static class LoginReq {
        @NotBlank(message = "请输入账号")
        private String username;
        @NotBlank(message = "请输入密码")
        private String password;
    }

    @Data
    public static class RegisterReq {
        @NotBlank(message = "请输入账号")
        private String username;
        @NotBlank(message = "请输入密码")
        private String password;
        @NotBlank(message = "请输入真实姓名")
        private String realName;
        @NotBlank(message = "请输入手机号")
        private String phone;
        private String buildingNo;
        private String roomNo;
    }
}
