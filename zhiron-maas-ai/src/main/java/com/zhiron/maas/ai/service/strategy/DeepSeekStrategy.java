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

import java.util.*;
import java.util.function.Consumer;

@Slf4j
@Component
@RequiredArgsConstructor
@Api(tags = "DeepSeek策略")
public class DeepSeekStrategy implements ModelStrategy {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public String getModelType() {
        return "deepseek";
    }

    @Override
    @Retryable(value = {Exception.class}, maxAttempts = 3, backoff = @Backoff(delay = 1000, multiplier = 2))
    public ChatResponse chat(ChatRequest request, AiModelConfig config) {
        long startTime = System.currentTimeMillis();
        String requestId = UUID.randomUUID().toString().replace("-", "");

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(config.getApiKey());

            Map<String, Object> body = buildRequestBody(request, config);
            HttpEntity<Map<String, Object>> httpEntity = new HttpEntity<>(body, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    config.getApiUrl(), HttpMethod.POST, httpEntity, String.class);

            JsonNode jsonNode = objectMapper.readTree(response.getBody());
            JsonNode choices = jsonNode.get("choices");
            JsonNode usage = jsonNode.get("usage");

            String content = choices.get(0).get("message").get("content").asText();
            int promptTokens = usage.get("prompt_tokens").asInt();
            int completionTokens = usage.get("completion_tokens").asInt();

            return ChatResponse.builder()
                    .requestId(requestId)
                    .modelType(getModelType())
                    .modelName(config.getModelName())
                    .content(content)
                    .promptTokens(promptTokens)
                    .completionTokens(completionTokens)
                    .totalTokens(promptTokens + completionTokens)
                    .durationMs(System.currentTimeMillis() - startTime)
                    .success(true)
                    .build();
        } catch (Exception e) {
            log.error("DeepSeek调用失败: {}", e.getMessage(), e);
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
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + config.getApiKey());

        Map<String, Object> body = buildRequestBody(request, config);
        OpenAiStreamHelper.streamChat(config.getApiUrl(), headers, body, objectMapper,
                chunkConsumer, onComplete, onError);
    }

    private Map<String, Object> buildRequestBody(ChatRequest request, AiModelConfig config) {
        Map<String, Object> body = new HashMap<>();
        body.put("model", config.getModelVersion());

        List<Map<String, Object>> messages = new ArrayList<>();
        if (request.getSystemPrompt() != null && !request.getSystemPrompt().isEmpty()) {
            Map<String, Object> systemMsg = new HashMap<>();
            systemMsg.put("role", "system");
            systemMsg.put("content", request.getSystemPrompt());
            messages.add(systemMsg);
        }
        Map<String, Object> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", MessageBuilder.buildOpenAiUserContent(request));
        messages.add(userMsg);

        body.put("messages", messages);
        body.put("max_tokens", request.getMaxTokens() != null ? request.getMaxTokens() : config.getMaxTokens());
        body.put("temperature", request.getTemperature() != null ? request.getTemperature() : config.getTemperature());
        return body;
    }
}
