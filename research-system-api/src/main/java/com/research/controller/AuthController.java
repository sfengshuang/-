package com.research.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.research.common.Result;
import com.research.dto.LoginRequest;
import com.research.entity.SysLoginLog;
import com.research.entity.User;
import com.research.security.JwtUtil;
import com.research.service.SysLoginLogService;
import com.research.service.UserService;
import com.research.vo.LoginVO;
import com.research.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserService userService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private SysLoginLogService sysLoginLogService;

    @PostMapping("/register")
    public Result<Void> register(@RequestBody User registerUser) {
        // 验证用户名格式（只能包含英文字母、数字、下划线）
        if (registerUser.getUsername() == null || registerUser.getUsername().isEmpty()) {
            return Result.error("用户名不能为空");
        }
        if (!registerUser.getUsername().matches("^[a-zA-Z0-9_]+$")) {
            return Result.error("用户名只能包含英文字母、数字和下划线");
        }
        if (registerUser.getUsername().length() < 3 || registerUser.getUsername().length() > 20) {
            return Result.error("用户名长度必须在3-20个字符之间");
        }

        // 检查用户名是否已存在
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, registerUser.getUsername());
        long count = userService.count(wrapper);

        if (count > 0) {
            return Result.error("用户名已存在，请更换其他用户名");
        }

        // 验证密码
        if (registerUser.getPassword() == null || registerUser.getPassword().isEmpty()) {
            return Result.error("密码不能为空");
        }
        if (registerUser.getPassword().length() < 6) {
            return Result.error("密码长度不能小于6位");
        }

        // 验证真实姓名
        if (registerUser.getRealName() == null || registerUser.getRealName().isEmpty()) {
            return Result.error("真实姓名不能为空");
        }

        // 验证邮箱格式（如果填写）
        if (registerUser.getEmail() != null && !registerUser.getEmail().isEmpty()) {
            if (!registerUser.getEmail().matches("^[\\w-]+(\\.[\\w-]+)*@[\\w-]+(\\.[\\w-]+)+$")) {
                return Result.error("邮箱格式不正确");
            }
        }

        // 验证手机号格式（如果填写）
        if (registerUser.getPhone() != null && !registerUser.getPhone().isEmpty()) {
            if (!registerUser.getPhone().matches("^1[3-9]\\d{9}$")) {
                return Result.error("手机号格式不正确");
            }
        }

        // 创建用户
        User user = new User();
        user.setUsername(registerUser.getUsername());
        user.setPassword(passwordEncoder.encode(registerUser.getPassword()));
        user.setRealName(registerUser.getRealName());
        user.setRole(registerUser.getRole() != null ? registerUser.getRole() : "user");
        user.setEmail(registerUser.getEmail());
        user.setPhone(registerUser.getPhone());
        user.setDepartment(registerUser.getDepartment());
        user.setStudentId(registerUser.getStudentId());
        user.setCreateTime(LocalDateTime.now());

        userService.save(user);
        return Result.success();
    }

    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest loginRequest, HttpServletRequest httpRequest) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.getUsername(),
                            loginRequest.getPassword()));

            SecurityContextHolder.getContext().setAuthentication(authentication);

            String token = jwtUtil.generateToken(loginRequest.getUsername());

            User user = userService.getByUsername(loginRequest.getUsername());
            UserVO userVO = new UserVO();
            BeanUtils.copyProperties(user, userVO);

            LoginVO loginVO = new LoginVO();
            loginVO.setToken(token);
            loginVO.setUserInfo(userVO);

            // 记录登录成功日志
            recordLoginLog(user.getId(), user.getUsername(), "login", 1, null, httpRequest);

            return Result.success(loginVO);
        } catch (Exception e) {
            // 记录登录失败日志
            recordLoginLog(null, loginRequest.getUsername(), "login", 0, e.getMessage(), httpRequest);
            throw e;
        }
    }

    @GetMapping("/info")
    public Result<UserVO> getUserInfo() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userService.getByUsername(username);
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return Result.success(userVO);
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest httpRequest) {
        try {
            // 记录登出日志
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                String username = authentication.getName();
                User user = userService.getByUsername(username);
                if (user != null) {
                    recordLoginLog(user.getId(), user.getUsername(), "logout", 1, null, httpRequest);
                }
            }
        } catch (Exception e) {
            // 日志记录失败不影响主流程
        } finally {
            SecurityContextHolder.clearContext();
        }
        return Result.success();
    }

    /**
     * 记录登录日志
     */
    private void recordLoginLog(Long userId, String username, String loginType,
            Integer status, String errorMessage, HttpServletRequest request) {
        try {
            SysLoginLog loginLog = new SysLoginLog();
            loginLog.setUserId(userId);
            loginLog.setUsername(username);
            loginLog.setLoginType(loginType);
            loginLog.setStatus(status);
            loginLog.setErrorMessage(errorMessage);
            loginLog.setIp(getIpAddress(request));
            loginLog.setUserAgent(request.getHeader("User-Agent"));
            loginLog.setLoginTime(LocalDateTime.now());

            sysLoginLogService.save(loginLog);
        } catch (Exception e) {
            // 日志记录失败不应影响主流程
            System.err.println("保存登录日志失败: " + e.getMessage());
        }
    }

    /**
     * 获取IP地址
     */
    private String getIpAddress(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }

        // 如果是多级代理，取第一个IP
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }

        return ip;
    }
}
