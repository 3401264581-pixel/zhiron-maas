package com.zhiron.maas.ai.openai.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhiron.maas.ai.apikey.entity.SysApiKey;
import com.zhiron.maas.ai.apikey.service.ApiKeyService;
import com.zhiron.maas.ai.auth.entity.LoginUser;
import com.zhiron.maas.ai.auth.utils.JwtUtil;
import com.zhiron.maas.ai.auth.utils.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * API Key + JWT 双模认证过滤器
 * 拦截 /v1/** 路径，支持 sk- API Key 和 JWT Token 两种认证方式
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApiKeyAuthFilter extends OncePerRequestFilter {

    private final ApiKeyService apiKeyService;
    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // 支持两种认证方式：Authorization Bearer 和 x-api-key
        String token = null;
        String xApiKey = request.getHeader("x-api-key");

        if (xApiKey != null && !xApiKey.isEmpty()) {
            // Anthropic格式认证
            token = xApiKey;
        } else {
            // OpenAI格式认证
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                token = authHeader.substring(7);
            }
        }

        if (token == null || token.isEmpty()) {
            sendError(response, 401, "Missing API Key or Authorization header", "authentication_error");
            return;
        }
        Long userId = null;

        try {
            // 尝试作为 API Key 认证
            if (token.startsWith("sk-")) {
                SysApiKey key = apiKeyService.getKeyByKey(token);
                if (key != null) {
                    userId = key.getUserId();
                    apiKeyService.updateLastUsed(token);
                    log.debug("API Key 认证成功: userId={}", userId);
                } else {
                    sendError(response, 401, "Invalid API Key", "authentication_error");
                    return;
                }
            } else {
                // 尝试作为 JWT Token 认证
                if (jwtUtil.validateToken(token)) {
                    userId = jwtUtil.getUserIdFromToken(token);
                    String username = jwtUtil.getUsernameFromToken(token);
                    LoginUser loginUser = new LoginUser();
                    loginUser.setUserId(userId);
                    loginUser.setUsername(username);
                    UserContext.set(loginUser);
                    log.debug("JWT 认证成功: userId={}", userId);
                } else {
                    sendError(response, 401, "Invalid or expired token", "authentication_error");
                    return;
                }
            }

            // 设置用户上下文
            UserContext.setUserId(userId);
            filterChain.doFilter(request, response);
        } finally {
            UserContext.remove();
        }
    }

    private void sendError(HttpServletResponse response, int status, String message, String type) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");

        Map<String, Object> error = new HashMap<>();
        error.put("message", message);
        error.put("type", type);

        Map<String, Object> body = new HashMap<>();
        body.put("error", error);

        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
