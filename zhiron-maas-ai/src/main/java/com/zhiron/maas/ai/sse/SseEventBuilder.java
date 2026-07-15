package com.zhiron.maas.ai.sse;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.Map;

/**
 * SSE事件JSON构建器
 */
public class SseEventBuilder {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static String chunkEvent(String content) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("type", "chunk");
            data.put("content", content);
            return MAPPER.writeValueAsString(data);
        } catch (Exception e) {
            return "{\"type\":\"chunk\",\"content\":\"\"}";
        }
    }

    public static String doneEvent(Integer totalTokens, Long durationMs, Long conversationId) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("type", "done");
            data.put("totalTokens", totalTokens != null ? totalTokens : 0);
            data.put("durationMs", durationMs != null ? durationMs : 0);
            if (conversationId != null) {
                data.put("conversationId", conversationId);
            }
            return MAPPER.writeValueAsString(data);
        } catch (Exception e) {
            return "{\"type\":\"done\",\"totalTokens\":0,\"durationMs\":0}";
        }
    }

    public static String errorEvent(String msg) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("type", "error");
            data.put("msg", msg != null ? msg : "未知错误");
            return MAPPER.writeValueAsString(data);
        } catch (Exception e) {
            return "{\"type\":\"error\",\"msg\":\"未知错误\"}";
        }
    }

    public static String startEvent(String requestId) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("type", "start");
            data.put("requestId", requestId);
            return MAPPER.writeValueAsString(data);
        } catch (Exception e) {
            return "{\"type\":\"start\"}";
        }
    }
}
