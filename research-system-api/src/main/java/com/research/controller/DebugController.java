package com.research.controller;

import com.research.common.Result;
import com.research.entity.User;
import com.research.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/debug")
public class DebugController {

    @Autowired
    private UserService userService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @PostMapping("/reset-password")
    public Result<String> resetPassword() {
        // 重置 admin 密码为 123456
        User admin = userService.getByUsername("admin");
        if (admin != null) {
            String encodedPassword = passwordEncoder.encode("123456");
            admin.setPassword(encodedPassword);
            userService.updateById(admin);
            return Result.success("密码已重置，新密码：123456，加密后：" + encodedPassword);
        }

        // 重置 zhangsan 密码为 123456
        User zhangsan = userService.getByUsername("zhangsan");
        if (zhangsan != null) {
            String encodedPassword = passwordEncoder.encode("123456");
            zhangsan.setPassword(encodedPassword);
            userService.updateById(zhangsan);
            return Result.success("密码已重置，新密码：123456，加密后：" + encodedPassword);
        }

        return Result.error("用户不存在");
    }
}
