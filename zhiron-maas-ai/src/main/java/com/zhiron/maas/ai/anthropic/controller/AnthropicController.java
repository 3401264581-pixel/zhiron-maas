package com.zhiron.maas.ai.anthropic.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhiron.maas.ai.anthropic.dto.*;
import com.zhiron.maas.ai.anthropic.service.AnthropicProxyService;
import com.zhiron.maas.ai.auth.utils.UserContext;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
@Api(tags = "Anthropic兼容接口")
public class AnthropicController {

    private final AnthropicProxyService anthropicProxyService;
    private final ObjectMapper objectMapper;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    @PostMapping(value = "/messages")
    @ApiOperation(value = "Messages", notes = "兼容Anthropic格式的Messages接口")
    public Object messages(
            @RequestBody AnthropicRequest request,
            @RequestHeader(value = "x-api-key", required = false) String xApiKey,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "anthropic-version", required = false) String anthropicVersion,
            HttpServletRequest httpRequest,
            HttpServletResponse response) {

        // 提取API Key（支持x-api-key和Authorization两种方式）
        String apiKey = extractApiKey(xApiKey, authorization);
        if (apiKey == null || apiKey.isEmpty()) {
            return ResponseEntity.status(401)
                    .body(AnthropicError.of("Missing API Key", "authentication_error"));
        }

        // 验证API Key
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return ResponseEntity.status(401)
                    .body(AnthropicError.of("Invalid API Key", "authentication_error"));
        }

        // 校验参数
        if (request.getModel() == null || request.getModel().isEmpty()) {
            return ResponseEntity.status(400)
                    .body(AnthropicError.of("model is required", "invalid_request_error"));
        }

        if (request.getMessages() == null || request.getMessages().isEmpty()) {
            return ResponseEntity.status(400)
                    .body(AnthropicError.of("messages is required", "invalid_request_error"));
        }

        if (request.getMaxTokens() == null || request.getMaxTokens() <= 0) {
            return ResponseEntity.status(400)
                    .body(AnthropicError.of("max_tokens is required and must be positive", "invalid_request_error"));
        }

        // 检查用户配额（余额检查会在实际调用时进行）
        // 这里简化处理，实际调用时如果余额不足会抛出异常

        // 流式输出
        if (Boolean.TRUE.equals(request.getStream())) {
            return handleStreamRequest(request, userId, response);
        }

        // 非流式请求
        try {
            AnthropicResponse anthropicResponse = anthropicProxyService.callProxy(request, userId);
            return ResponseEntity.ok(anthropicResponse);
        } catch (Exception e) {
            log.error("Anthropic请求失败: {}", e.getMessage(), e);
            return ResponseEntity.status(500)
                    .body(AnthropicError.of(e.getMessage(), "api_error"));
        }
    }

    private SseEmitter handleStreamRequest(AnthropicRequest request, Long userId, HttpServletResponse response) {
        // 设置响应头
        response.setContentType(MediaType.TEXT_EVENT_STREAM_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("Connection", "keep-alive");
        response.setHeader("X-Accel-Buffering", "no");

        SseEmitter emitter = new SseEmitter(300000L);

        executor.submit(() -> {
            try {
                anthropicProxyService.streamProxy(request, userId,
                        // onStart
                        startChunk -> {
                            try {
                                emitter.send(SseEmitter.event()
                                        .name("message_start")
                                        .data(objectMapper.writeValueAsString(startChunk)));
                            } catch (IOException e) {
                                log.error("发送start chunk失败: {}", e.getMessage());
                            }
                        },
                        // onChunk
                        chunk -> {
                            try {
                                emitter.send(SseEmitter.event()
                                        .name("content_block_delta")
                                        .data(objectMapper.writeValueAsString(chunk)));
                            } catch (IOException e) {
                                log.error("发送content chunk失败: {}", e.getMessage());
                            }
                        },
                        // onComplete
                        completeChunk -> {
                            try {
                                emitter.send(SseEmitter.event()
                                        .name("message_stop")
                                        .data(objectMapper.writeValueAsString(completeChunk)));
                            } catch (IOException e) {
                                log.error("发送complete chunk失败: {}", e.getMessage());
                            }
                            emitter.complete();
                        },
                        // onError
                        error -> {
                            try {
                                emitter.send(SseEmitter.event()
                                        .name("error")
                                        .data(objectMapper.writeValueAsString(
                                                AnthropicError.of(error, "api_error"))));
                            } catch (IOException e) {
                                log.error("发送error失败: {}", e.getMessage());
                            }
                            emitter.completeWithError(new RuntimeException(error));
                        }
                );
            } catch (Exception e) {
                log.error("流式请求处理失败: {}", e.getMessage(), e);
                try {
                    emitter.send(SseEmitter.event()
                            .data(objectMapper.writeValueAsString(
                                    AnthropicError.of(e.getMessage(), "api_error"))));
                } catch (IOException ex) {
                    // ignore
                }
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }

    private String extractApiKey(String xApiKey, String authorization) {
        if (xApiKey != null && !xApiKey.isEmpty()) {
            return xApiKey;
        }
        if (authorization != null && authorization.startsWith("Bearer ")) {
            return authorization.substring(7);
        }
        return null;
    }
}
