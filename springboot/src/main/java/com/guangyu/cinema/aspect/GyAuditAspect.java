package com.guangyu.cinema.aspect;

import com.guangyu.cinema.common.UserContext;
import com.guangyu.cinema.common.annotation.GyAudit;
import com.guangyu.cinema.entity.User;
import com.guangyu.cinema.mapper.UserMapper;
import com.guangyu.cinema.service.GyAuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.Map;

/**
 * 后台操作审计切面：仅记录成功执行的后台写操作；日志写入失败不影响主流程
 */
@Aspect
@Component
public class GyAuditAspect {

    private static final Logger log = LoggerFactory.getLogger(GyAuditAspect.class);

    private final GyAuditLogService gyAuditLogService;
    private final UserMapper userMapper;

    public GyAuditAspect(GyAuditLogService gyAuditLogService, UserMapper userMapper) {
        this.gyAuditLogService = gyAuditLogService;
        this.userMapper = userMapper;
    }

    @Around("@annotation(gyAudit)")
    public Object around(ProceedingJoinPoint joinPoint, GyAudit gyAudit) throws Throwable {
        Object result = joinPoint.proceed();
        try {
            writeLog(joinPoint, gyAudit);
        } catch (Exception e) {
            log.warn("记录操作日志失败（不影响业务）：{}", e.toString());
        }
        return result;
    }

    private void writeLog(ProceedingJoinPoint joinPoint, GyAudit gyAudit) {
        Long operatorId = UserContext.getUserId();
        String operatorName = "";
        if (operatorId != null) {
            User user = userMapper.selectById(operatorId);
            if (user != null) {
                operatorName = user.getNickname() != null && !user.getNickname().isBlank()
                        ? user.getNickname() : user.getUsername();
            }
        }
        Object[] args = joinPoint.getArgs();
        String targetId = "";
        for (Object arg : args) {
            if (arg instanceof Long || arg instanceof Integer || arg instanceof String) {
                targetId = String.valueOf(arg);
                break;
            }
        }
        String detail = joinPoint.getSignature().getName() + summarize(args);
        gyAuditLogService.record(operatorId, operatorName, gyAudit.module(), gyAudit.action(),
                targetId, detail, clientIp());
    }

    private String summarize(Object[] args) {
        if (args == null || args.length == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder("（");
        boolean first = true;
        for (Object arg : args) {
            if (arg == null || arg instanceof HttpServletRequest || arg instanceof HttpServletResponse
                    || arg instanceof MultipartFile || arg instanceof byte[]) {
                continue;
            }
            String desc = describe(arg);
            if (desc.isEmpty()) {
                continue;
            }
            if (!first) {
                sb.append(", ");
            }
            sb.append(desc);
            first = false;
        }
        sb.append("）");
        return first ? "" : sb.toString();
    }

    private String describe(Object arg) {
        if (arg instanceof Number || arg instanceof Boolean) {
            return String.valueOf(arg);
        }
        if (arg instanceof String s) {
            return s.length() > 60 ? s.substring(0, 60) + "…" : s;
        }
        if (arg instanceof Map<?, ?> map) {
            StringBuilder sb = new StringBuilder();
            int count = 0;
            for (Map.Entry<?, ?> e : map.entrySet()) {
                String key = String.valueOf(e.getKey());
                if (sensitive(key)) {
                    continue;
                }
                if (count++ > 0) {
                    sb.append(", ");
                }
                sb.append(key).append("=").append(shortValue(e.getValue()));
                if (count >= 6) {
                    break;
                }
            }
            return sb.toString();
        }
        if (arg instanceof Collection<?> col) {
            return "size=" + col.size();
        }
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (Field field : arg.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic()) {
                continue;
            }
            String name = field.getName();
            if (sensitive(name)) {
                continue;
            }
            try {
                field.setAccessible(true);
                Object value = field.get(arg);
                if (value == null || value instanceof Collection<?> || value.getClass().isArray()
                        || value instanceof MultipartFile) {
                    continue;
                }
                if (!(value instanceof Number || value instanceof Boolean || value instanceof CharSequence
                        || value instanceof Enum<?>)) {
                    continue;
                }
                if (count++ > 0) {
                    sb.append(", ");
                }
                sb.append(name).append("=").append(shortValue(value));
                if (count >= 6) {
                    break;
                }
            } catch ( Exception ignored) {
                // ignore inaccessible fields
            }
        }
        return sb.toString();
    }

    private String shortValue(Object value) {
        if (value == null) {
            return "null";
        }
        String s = String.valueOf(value);
        return s.length() > 80 ? s.substring(0, 80) + "…" : s;
    }

    private boolean sensitive(String name) {
        String lower = name == null ? "" : name.toLowerCase();
        return lower.contains("password") || lower.contains("token") || lower.contains("secret")
                || lower.contains("apikey") || lower.contains("credential");
    }

    private String clientIp() {
        try {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
                HttpServletRequest request = attrs.getRequest();
                String forwarded = request.getHeader("X-Forwarded-For");
                if (forwarded != null && !forwarded.isBlank()) {
                    return forwarded.split(",")[0].trim();
                }
                return request.getRemoteAddr();
            }
        } catch (Exception ignored) {
            // ignore
        }
        return "";
    }
}
