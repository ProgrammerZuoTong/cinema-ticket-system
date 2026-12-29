package com.guangyu.cinema.security;

import com.guangyu.cinema.common.UserContext;
import com.guangyu.cinema.common.annotation.Anonymous;
import com.guangyu.cinema.common.constant.CommonConstant;
import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.common.exception.ErrorCode;
import com.guangyu.cinema.entity.User;
import com.guangyu.cinema.mapper.UserMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT 认证拦截器：
 * 1. 解析请求头中的 Token，校验用户仍然存在且未被禁用，并写入 UserContext；
 * 2. 标注 @Anonymous 的公开接口可直接访问（已登录时仍会解析身份，用于个性化展示）；
 * 3. 其余接口未登录返回 401；账号被禁用返回 403。
 */
@Component
public class JwtAuthInterceptor implements HandlerInterceptor {

    private final JwtUtils jwtUtils;
    private final UserMapper userMapper;

    public JwtAuthInterceptor(JwtUtils jwtUtils, UserMapper userMapper) {
        this.jwtUtils = jwtUtils;
        this.userMapper = userMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        boolean disabled = false;
        // 尝试解析 Token（公开接口也解析，便于个性化展示）
        String header = request.getHeader(CommonConstant.TOKEN_HEADER);
        if (header != null && header.startsWith(CommonConstant.TOKEN_PREFIX)) {
            String token = header.substring(CommonConstant.TOKEN_PREFIX.length());
            Claims claims = jwtUtils.parseToken(token);
            if (claims != null) {
                try {
                    Long userId = Long.valueOf(claims.getSubject());
                    // 以数据库为准：用户被禁用或删除后，已签发的 Token 立即失效
                    User user = userMapper.selectById(userId);
                    if (user != null && user.getStatus() != null && user.getStatus() == 1) {
                        UserContext.set(userId, user.getRole());
                    } else if (user != null) {
                        disabled = true;
                    }
                } catch (Exception ignored) {
                    UserContext.clear();
                }
            }
        }
        boolean anonymous = handlerMethod.hasMethodAnnotation(Anonymous.class)
                || handlerMethod.getBeanType().isAnnotationPresent(Anonymous.class);
        if (anonymous) {
            return true;
        }
        if (UserContext.getUserId() == null) {
            if (disabled) {
                throw new BusinessException(ErrorCode.FORBIDDEN.getCode(), "账号已被禁用，请联系管理员");
            }
            throw new BusinessException(ErrorCode.UNAUTHORIZED.getCode(), ErrorCode.UNAUTHORIZED.getMsg());
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
