package com.zhiron.maas.ai.service.strategy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhiron.maas.ai.dto.ChatRequest;
import com.zhiron.maas.ai.dto.ChatResponse;
import com.zhiron.maas.ai.entity.AiModelConfig;
import io.swagger.annotations.Api;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;

@Slf4j
@Component
@RequiredArgsConstructor
@Api(tags = "MiMo策略")
public class MiMoStrategy implements ModelStrategy {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public String getModelType() {
        return "mimo";
    }

    @Override
    @Retryable(value = {Exception.class}, maxAttempts = 3, backoff = @Backoff(delay = 1000, multiplier = 2))
    public ChatResponse chat(ChatRequest request, AiModelConfig config) {
        long startTime = System.currentTimeMillis();
        String requestId = UUID.randomUUID().toString().replace("-", "");

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("x-api-key", config.getApiKey());
            headers.set("anthropic-version", "2023-06-01");

            Map<String, Object> body = buildRequestBody(request, config);
            HttpEntity<Map<String, Object>> httpEntity = new HttpEntity<>(body, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    config.getApiUrl(), HttpMethod.POST, httpEntity, String.class);

            JsonNode jsonNode = objectMapper.readTree(response.getBody());
            JsonNode content = jsonNode.get("content");
            JsonNode usage = jsonNode.get("usage");

            String text = content.get(0).get("text").asText();
            int promptTokens = usage.get("input_tokens").asInt();
            int completionTokens = usage.get("output_tokens").asInt();

            return ChatResponse.builder()
                    .requestId(requestId)
                    .modelType(getModelType())
                    .modelName(config.getModelName())
                    .content(text)
                    .promptTokens(promptTokens)
                    .completionTokens(completionTokens)
                    .totalTokens(promptTokens + completionTokens)
                    .durationMs(System.currentTimeMillis() - startTime)
                    .success(true)
                    .build();
        } catch (Exception e) {
            log.error("MiMo调用失败: {}", e.getMessage(), e);
            return ChatResponse.builder()
                    .requestId(requestId)
                    .modelType(getModelType())
                    .modelName(config.getModelName())
                    .durationMs(System.currentTimeMillis() - startTime)
                    .success(false)
                    .errorMsg(e.getMessage())
                    .build();
        }
    }

    @Override
    public void streamChat(ChatRequest request, AiModelConfig config,
                           Consumer<String> chunkConsumer,
                           Consumer<ChatResponse> onComplete,
                           Consumer<String> onError) {
        String requestId = UUID.randomUUID().toString().replace("-", "");
        long startTime = System.currentTimeMillis();
        StringBuilder fullContent = new StringBuilder();
        int[] tokenCounts = {0, 0}; // [input, output]

        HttpURLConnection conn = null;
        try {
            Map<String, Object> body = buildRequestBody(request, config);
            body.put("stream", true);
            String jsonBody = objectMapper.writeValueAsString(body);

            URL url = new URL(config.getApiUrl());
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(300000);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Accept", "text/event-stream");
            conn.setRequestProperty("x-api-key", config.getApiKey());
            conn.setRequestProperty("anthropic-version", "2023-06-01");

            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
                os.flush();
            }

            int responseCode = conn.getResponseCode();
            if (responseCode != 200) {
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

            // 解析Anthropic SSE格式
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                String currentEvent = null;
                while ((line = reader.readLine()) != null) {
                    if (line.isEmpty()) {
                        currentEvent = null;
                        continue;
                    }
                    if (line.startsWith("event: ")) {
                        currentEvent = line.substring(7).trim();
                        continue;
                    }
                    if (line.startsWith("data: ")) {
                        String data = line.substring(6).trim();
                        try {
                            JsonNode node = objectMapper.readTree(data);
                            String type = node.has("type") ? node.get("type").asText() : "";

                            if ("content_block_delta".equals(type)) {
                                JsonNode delta = node.get("delta");
                                if (delta != null && delta.has("text")) {
                                    String text = delta.get("text").asText("");
                                    if (!text.isEmpty()) {
                                        fullContent.append(text);
                                        chunkConsumer.accept(text);
                                    }
                                }
                            } else if ("message_delta".equals(type)) {
                                // 提取output token
                                if (node.has("usage")) {
                                    JsonNode usage = node.get("usage");
                                    if (usage.has("output_tokens")) {
                                        tokenCounts[1] = usage.get("output_tokens").asInt();
                                    }
                                }
                            } else if ("message_start".equals(type)) {
                                // 提取input token
                                if (node.has("message") && node.get("message").has("usage")) {
                                    JsonNode usage = node.get("message").get("usage");
                                    if (usage.has("input_tokens")) {
                                        tokenCounts[0] = usage.get("input_tokens").asInt();
                                    }
                                }
                            } else if ("error".equals(type)) {
                                String errMsg = node.has("error") ? node.get("error").get("message").asText() : "流式调用失败";
                                onError.accept(errMsg);
                                return;
                            }
                        } catch (Exception e) {
                            log.debug("解析Anthropic SSE数据失败: {}", e.getMessage());
                        }
                    }
                }
            }

            int inputTokens = tokenCounts[0];
            int outputTokens = tokenCounts[1] > 0 ? tokenCounts[1] : estimateTokens(fullContent.toString());

            ChatResponse response = ChatResponse.builder()
                    .requestId(requestId)
                    .modelType(getModelType())
                    .modelName(config.getModelName())
                    .content(fullContent.toString())
                    .promptTokens(inputTokens)
                    .completionTokens(outputTokens)
                    .totalTokens(inputTokens + outputTokens)
                    .durationMs(System.currentTimeMillis() - startTime)
                    .success(true)
                    .build();
            onComplete.accept(response);

        } catch (Exception e) {
            log.error("MiMo流式调用异常: {}", e.getMessage(), e);
            onError.accept(e.getMessage());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private int estimateTokens(String text) {
        if (text == null || text.isEmpty()) return 0;
        int chineseChars = 0;
        for (char c : text.toCharArray()) {
            if (Character.toString(c).matches("[\\u4e00-\\u9fa5]")) {
                chineseChars++;
            }
        }
        int otherChars = text.length() - chineseChars;
        return (chineseChars / 2) + (otherChars / 4) + 1;
    }

    private Map<String, Object> buildRequestBody(ChatRequest request, AiModelConfig config) {
        Map<String, Object> body = new HashMap<>();
        body.put("model", config.getModelVersion());
        body.put("max_tokens", request.getMaxTokens() != null ? request.getMaxTokens() : config.getMaxTokens());

        // 使用 Anthropic 顶层 system 字段
        if (request.getSystemPrompt() != null && !request.getSystemPrompt().isEmpty()) {
            body.put("system", request.getSystemPrompt());
        }

        List<Map<String, Object>> messages = new ArrayList<>();
        Map<String, Object> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", MessageBuilder.buildAnthropicUserContent(request));
        messages.add(userMsg);

        body.put("messages", messages);
        return body;
    }
}
