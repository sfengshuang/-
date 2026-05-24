package com.research.aspect;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.research.annotation.SysLog;
import com.research.entity.User;
import com.research.service.SysLogService;
import com.research.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.time.LocalDateTime;

/**
 * 系统日志AOP切面
 * 自动记录带有@SysLog注解的方法调用
 */
@Aspect
@Component
public class SysLogAspect {

    @Autowired
    private SysLogService sysLogService;

    @Autowired
    private UserService userService;

    /**
     * 定义切点：所有带有@SysLog注解的方法
     */
    @Pointcut("@annotation(com.research.annotation.SysLog)")
    public void logPointcut() {
    }

    /**
     * 环绕通知：记录方法执行前后的信息
     */
    @Around("logPointcut()")
    public Object around(ProceedingJoinPoint point) throws Throwable {
        long beginTime = System.currentTimeMillis();

        // 执行方法
        Object result = null;
        Exception exception = null;
        try {
            result = point.proceed();
        } catch (Exception e) {
            exception = e;
            throw e;
        } finally {
            // 计算执行时间
            long executeTime = System.currentTimeMillis() - beginTime;

            // 保存日志
            saveLog(point, executeTime, result, exception);
        }

        return result;
    }

    /**
     * 保存日志信息
     */
    private void saveLog(ProceedingJoinPoint joinPoint, long executeTime, Object result, Exception exception) {
        try {
            // 获取方法签名
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();

            // 修复：直接从 MethodSignature 获取方法，避免CGLIB代理类问题
            Method method = signature.getMethod();

            // 获取@SysLog注解
            SysLog sysLogAnnotation = method.getAnnotation(SysLog.class);
            if (sysLogAnnotation == null) {
                return;
            }

            // 创建日志实体（使用完整类名避免冲突）
            com.research.entity.SysLog log = new com.research.entity.SysLog();

            // 获取当前用户信息
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                String username = authentication.getName();
                log.setUsername(username);

                // 查询用户ID
                LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
                wrapper.eq(User::getUsername, username);
                User user = userService.getOne(wrapper);
                if (user != null) {
                    log.setUserId(user.getId());
                }
            }

            // 设置模块和操作类型
            log.setModule(sysLogAnnotation.module());
            log.setOperation(sysLogAnnotation.operation());

            // 设置方法名
            log.setMethod(joinPoint.getTarget().getClass().getName() + "." + signature.getName() + "()");

            // 设置请求参数（简化处理，只记录前500个字符）
            String params = getMethodParams(joinPoint);
            if (params.length() > 500) {
                params = params.substring(0, 500) + "...";
            }
            log.setParams(params);

            // 设置IP地址
            log.setIp(getIpAddress());

            // 设置User-Agent
            log.setUserAgent(getUserAgent());

            // 设置执行状态
            if (exception != null) {
                log.setStatus(0); // 失败
                String errorMessage = exception.getMessage();
                if (errorMessage != null && errorMessage.length() > 1000) {
                    errorMessage = errorMessage.substring(0, 1000);
                }
                log.setErrorMessage(errorMessage);
            } else {
                log.setStatus(1); // 成功
            }

            // 设置执行时间
            log.setExecuteTime((int) executeTime);

            // 设置创建时间
            log.setCreateTime(LocalDateTime.now());

            // 保存日志
            sysLogService.save(log);
        } catch (Exception e) {
            // 日志记录失败不应影响主流程
            System.err.println("保存系统日志失败: " + e.getMessage());
        }
    }

    /**
     * 获取方法参数
     */
    private String getMethodParams(ProceedingJoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();
        if (args == null || args.length == 0) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < args.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            if (args[i] == null) {
                sb.append("null");
            } else {
                // 简化处理，只记录toString()
                String paramStr = args[i].toString();
                if (paramStr.length() > 200) {
                    paramStr = paramStr.substring(0, 200) + "...";
                }
                sb.append(paramStr);
            }
        }
        return sb.toString();
    }

    /**
     * 获取IP地址
     */
    private String getIpAddress() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder
                    .getRequestAttributes();
            if (attributes == null) {
                return "unknown";
            }
            HttpServletRequest request = attributes.getRequest();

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
        } catch (Exception e) {
            return "unknown";
        }
    }

    /**
     * 获取User-Agent
     */
    private String getUserAgent() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder
                    .getRequestAttributes();
            if (attributes == null) {
                return "unknown";
            }
            HttpServletRequest request = attributes.getRequest();
            String userAgent = request.getHeader("User-Agent");
            return userAgent != null ? userAgent : "unknown";
        } catch (Exception e) {
            return "unknown";
        }
    }
}
