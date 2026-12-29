package com.guangyu.cinema.security;

import com.guangyu.cinema.common.UserContext;
import com.guangyu.cinema.common.annotation.RequireRole;
import com.guangyu.cinema.common.constant.CommonConstant;
import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.common.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 管理员鉴权拦截器：管理端 /api/gy/v1/admin/** 接口必须为 ADMIN 角色
 */
@Component
public class AdminAuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        String required = null;
        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (requireRole != null) {
            required = requireRole.value();
        } else if (request.getRequestURI().startsWith("/api/gy/v1/admin")) {
            required = CommonConstant.ROLE_ADMIN;
        }
        if (required != null && !required.equals(UserContext.getRole())) {
            throw new BusinessException(ErrorCode.FORBIDDEN.getCode(), ErrorCode.FORBIDDEN.getMsg());
        }
        return true;
    }
}
