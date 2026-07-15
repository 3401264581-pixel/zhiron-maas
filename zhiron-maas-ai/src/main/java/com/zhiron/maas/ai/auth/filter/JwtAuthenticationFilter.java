package com.zhiron.maas.ai.auth.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhiron.maas.ai.auth.entity.LoginUser;
import com.zhiron.maas.ai.auth.utils.JwtUtil;
import com.zhiron.maas.ai.auth.utils.UserContext;
import com.zhiron.maas.ai.common.Result;
import com.zhiron.maas.ai.common.ResultCode;
import com.zhiron.maas.ai.rbac.service.PermissionService;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.util.Set;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String TOKEN_BLACKLIST_PREFIX = "auth:token:blacklist:";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;
    private final RedisTemplate<String, Object> redisTemplate;
    private final PermissionService permissionService;
    private final ObjectMapper objectMapper;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();

        // 白名单直接放行
        if (isWhiteListed(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        // 解析Token
        String token = resolveToken(request);
        if (!StringUtils.hasText(token)) {
            writeUnauthorized(response, "未提供认证Token");
            return;
        }

        // 校验Token是否在黑名单中
        if (isTokenBlacklisted(token)) {
            writeUnauthorized(response, "Token已失效，请重新登录");
            return;
        }

        // 校验Token有效性
        if (!jwtUtil.validateToken(token)) {
            writeUnauthorized(response, "Token已过期或无效");
            return;
        }

        // 解析用户信息并放入上下文
        try {
            Claims claims = jwtUtil.parseToken(token);
            Long userId = claims.get("userId", Long.class);
            String username = claims.getSubject();

            // 从JWT解析角色
            Set<String> roles = jwtUtil.getRolesFromToken(token);

            // 从缓存/数据库加载权限
            Set<String> permissions = permissionService.getUserPermissions(userId);

            LoginUser loginUser = LoginUser.builder()
                    .userId(userId)
                    .username(username)
                    .roles(roles)
                    .permissions(permissions)
                    .build();

            UserContext.set(loginUser);
            filterChain.doFilter(request, response);
        } catch (Exception e) {
            log.error("Token解析异常: {}", e.getMessage());
            writeUnauthorized(response, "Token解析失败");
        } finally {
            UserContext.remove();
        }
    }

    /**
     * 白名单路径
     */
    private boolean isWhiteListed(String path) {
        return pathMatcher.match("/auth/login", path)
                || pathMatcher.match("/auth/register", path)
                || pathMatcher.match("/swagger**/**", path)
                || pathMatcher.match("/v3/api-docs/**", path)
                || pathMatcher.match("/webjars/**", path);
    }

    /**
     * 从Header中解析Token
     */
    private String resolveToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith(BEARER_PREFIX)) {
            return bearerToken.substring(BEARER_PREFIX.length());
        }
        return null;
    }

    /**
     * 检查Token是否在黑名单中
     */
    private boolean isTokenBlacklisted(String token) {
        String key = TOKEN_BLACKLIST_PREFIX + token;
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    /**
     * 写入401响应
     */
    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        Result<?> result = Result.fail(ResultCode.UNAUTHORIZED.getCode(), message);
        response.getWriter().write(objectMapper.writeValueAsString(result));
    }
}
