package com.zhiron.maas.ai.sse;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SSE连接管理器
 */
@Slf4j
@Component
public class SseEmitterManager {

    private final Map<String, SseEmitter> emitterMap = new ConcurrentHashMap<>();

    /**
     * 创建SSE连接
     */
    public SseEmitter create(String requestId) {
        // 超时时间5分钟
        SseEmitter emitter = new SseEmitter(300000L);
        emitterMap.put(requestId, emitter);

        emitter.onCompletion(() -> {
            emitterMap.remove(requestId);
            log.debug("SSE连接完成: {}", requestId);
        });
        emitter.onTimeout(() -> {
            emitterMap.remove(requestId);
            log.debug("SSE连接超时: {}", requestId);
        });
        emitter.onError(e -> {
            emitterMap.remove(requestId);
            log.warn("SSE连接异常: {}, {}", requestId, e.getMessage());
        });

        return emitter;
    }

    /**
     * 发送数据（带event名称，用于内部SSE格式）
     */
    public void send(String requestId, String data) {
        SseEmitter emitter = emitterMap.get(requestId);
        if (emitter == null) return;
        try {
            emitter.send(SseEmitter.event()
                    .id(requestId)
                    .name("message")
                    .data(data));
        } catch (IOException e) {
            log.warn("SSE发送失败: {}", e.getMessage());
            emitterMap.remove(requestId);
        }
    }

    /**
     * 发送纯数据（不带event名称，用于OpenAI兼容SSE格式）
     * 输出格式: data: {...}\n\n
     */
    public void sendData(String requestId, String data) {
        SseEmitter emitter = emitterMap.get(requestId);
        if (emitter == null) return;
        try {
            emitter.send(SseEmitter.event().data(data));
        } catch (IOException e) {
            log.warn("SSE发送失败: {}", e.getMessage());
            emitterMap.remove(requestId);
        }
    }

    /**
     * 发送完成
     */
    public void complete(String requestId) {
        SseEmitter emitter = emitterMap.remove(requestId);
        if (emitter != null) {
            emitter.complete();
        }
    }

    /**
     * 发送错误
     */
    public void completeWithError(String requestId, String error) {
        SseEmitter emitter = emitterMap.remove(requestId);
        if (emitter != null) {
            emitter.completeWithError(new RuntimeException(error));
        }
    }
}
