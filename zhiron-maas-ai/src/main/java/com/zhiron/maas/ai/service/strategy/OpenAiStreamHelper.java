package com.zhiron.maas.ai.service.strategy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhiron.maas.ai.dto.ChatResponse;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * OpenAI兼容API流式调用共用逻辑
 * 适用于: DeepSeek, OpenAI, Qwen, Zhipu
 */
@Slf4j
public class OpenAiStreamHelper {

    /**
     * 执行OpenAI兼容的流式调用
     *
     * @param apiUrl        API地址
     * @param headers       请求头(不含Content-Type)
     * @param body          请求体(会自动添加 stream:true)
     * @param objectMapper  JSON解析器
     * @param chunkConsumer 增量内容回调
     * @param onComplete    完成回调(含Token统计)
     * @param onError       错误回调
     */
    public static void streamChat(String apiUrl, Map<String, String> headers,
                                   Map<String, Object> body, ObjectMapper objectMapper,
                                   Consumer<String> chunkConsumer,
                                   Consumer<ChatResponse> onComplete,
                                   Consumer<String> onError) {
        String requestId = UUID.randomUUID().toString().replace("-", "");
        long startTime = System.currentTimeMillis();
        StringBuilder fullContent = new StringBuilder();
        Integer promptTokens = null;
        Integer completionTokens = null;

        HttpURLConnection conn = null;
        try {
            // 添加流式参数
            body.put("stream", true);

            String jsonBody = objectMapper.writeValueAsString(body);

            URL url = new URL(apiUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(300000); // 5分钟读取超时
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Accept", "text/event-stream");

            for (Map.Entry<String, String> entry : headers.entrySet()) {
                conn.setRequestProperty(entry.getKey(), entry.getValue());
            }

            // 发送请求
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
                os.flush();
            }

            int responseCode = conn.getResponseCode();
            if (responseCode != 200) {
                // 读取错误响应
                StringBuilder errorBody = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        errorBody.append(line);
                    }
                }
                onError.accept("API返回错误: HTTP " + responseCode + " - " + errorBody.toString());
                return;
            }

            // 读取SSE流
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.isEmpty() || line.startsWith(":")) {
                        continue; // 跳过空行和注释
                    }
                    if (line.startsWith("data: ")) {
                        String data = line.substring(6).trim();
                        if ("[DONE]".equals(data)) {
                            break;
                        }
                        try {
                            JsonNode node = objectMapper.readTree(data);

                            // 检查是否有错误
                            if (node.has("error")) {
                                onError.accept(node.get("error").get("message").asText("流式调用失败"));
                                return;
                            }

                            // 提取增量内容
                            JsonNode choices = node.get("choices");
                            if (choices != null && choices.size() > 0) {
                                JsonNode delta = choices.get(0).get("delta");
                                if (delta != null && delta.has("content")) {
                                    String content = delta.get("content").asText("");
                                    if (!content.isEmpty()) {
                                        fullContent.append(content);
                                        chunkConsumer.accept(content);
                                    }
                                }
                            }

                            // 提取usage信息(可能在最后一个chunk)
                            if (node.has("usage")) {
                                JsonNode usage = node.get("usage");
                                if (usage.has("prompt_tokens")) {
                                    promptTokens = usage.get("prompt_tokens").asInt();
                                }
                                if (usage.has("completion_tokens")) {
                                    completionTokens = usage.get("completion_tokens").asInt();
                                }
                            }
                        } catch (Exception e) {
                            log.debug("解析SSE数据行失败: {}, line: {}", e.getMessage(), data);
                        }
                    }
                }
            }

            // 构建完成响应
            int compTokens = completionTokens != null ? completionTokens : estimateTokens(fullContent.toString());
            int promTokens = promptTokens != null ? promptTokens : 0;

            ChatResponse response = ChatResponse.builder()
                    .requestId(requestId)
                    .content(fullContent.toString())
                    .promptTokens(promTokens)
                    .completionTokens(compTokens)
                    .totalTokens(promTokens + compTokens)
                    .durationMs(System.currentTimeMillis() - startTime)
                    .success(true)
                    .build();
            onComplete.accept(response);

        } catch (Exception e) {
            log.error("流式调用异常: {}", e.getMessage(), e);
            onError.accept(e.getMessage());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /**
     * 粗略估算Token数(当API未返回usage时使用)
     */
    private static int estimateTokens(String text) {
        if (text == null || text.isEmpty()) return 0;
        // 粗略: 英文约4字符/token, 中文约2字符/token
        int chineseChars = 0;
        for (char c : text.toCharArray()) {
            if (Character.toString(c).matches("[\\u4e00-\\u9fa5]")) {
                chineseChars++;
            }
        }
        int otherChars = text.length() - chineseChars;
        return (chineseChars / 2) + (otherChars / 4) + 1;
    }
}
