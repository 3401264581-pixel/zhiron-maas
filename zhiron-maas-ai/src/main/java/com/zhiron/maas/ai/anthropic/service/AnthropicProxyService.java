package com.zhiron.maas.ai.anthropic.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhiron.maas.ai.anthropic.dto.AnthropicRequest;
import com.zhiron.maas.ai.anthropic.dto.AnthropicResponse;
import com.zhiron.maas.ai.anthropic.dto.AnthropicStreamChunk;
import com.zhiron.maas.ai.entity.AiModelConfig;
import com.zhiron.maas.ai.openai.service.ModelNameResolver;
import com.zhiron.maas.ai.service.router.ModelRouter;
import com.zhiron.maas.ai.wallet.service.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnthropicProxyService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final WalletService walletService;
    private final ModelNameResolver modelNameResolver;
    private final ModelRouter modelRouter;

    @Value("${anthropic.deepseek.api-key:}")
    private String deepseekApiKey;

    @Value("${anthropic.deepseek.base-url:}")
    private String deepseekBaseUrl;

    @Value("${anthropic.mimo.api-key:}")
    private String mimoApiKey;

    @Value("${anthropic.mimo.base-url:}")
    private String mimoBaseUrl;

    /**
     * 根据模型名获取上游配置（带模型名翻译）
     */
    private UpstreamConfig getUpstreamConfig(String model) {
        try {
            String modelType = modelNameResolver.resolve(model);
            AiModelConfig config = modelRouter.getModelConfig(modelType);

            // Anthropic代理使用独立的baseUrl（application.yml中的anthropic.*.base-url）
            // 而不是数据库中的api_url（数据库存的是OpenAI格式的API地址）
            String baseUrl;
            String apiKey;
            if ("deepseek".equals(modelType)) {
                baseUrl = deepseekBaseUrl;
                apiKey = deepseekApiKey;
            } else if ("mimo".equals(modelType)) {
                baseUrl = mimoBaseUrl;
                apiKey = mimoApiKey;
            } else {
                // 其他模型直接从数据库读
                baseUrl = config.getApiUrl();
                apiKey = config.getApiKey();
            }

            String translatedModel = config.getModelVersion() != null ? config.getModelVersion() : model;
            return new UpstreamConfig(baseUrl, apiKey, translatedModel);
        } catch (Exception e) {
            log.warn("数据库模型配置未找到，回退到硬编码配置: model={}, error={}", model, e.getMessage());
            if (model.toLowerCase().startsWith("deepseek")) {
                return new UpstreamConfig(deepseekBaseUrl, deepseekApiKey, model);
            } else if (model.toLowerCase().startsWith("mimo")) {
                return new UpstreamConfig(mimoBaseUrl, mimoApiKey, model);
            }
            throw new IllegalArgumentException("Unsupported model: " + model);
        }
    }

    /**
     * 复制请求并替换模型名
     */
    private AnthropicRequest copyWithModel(AnthropicRequest original, String newModel) {
        AnthropicRequest copy = new AnthropicRequest();
        copy.setModel(newModel);
        copy.setMessages(original.getMessages());
        copy.setMaxTokens(original.getMaxTokens());
        copy.setStream(original.getStream());
        copy.setTemperature(original.getTemperature());
        copy.setTopP(original.getTopP());
        copy.setSystem(original.getSystem());
        return copy;
    }

    /**
     * 非流式调用代理
     */
    public AnthropicResponse callProxy(AnthropicRequest request, Long userId) {
        UpstreamConfig config = getUpstreamConfig(request.getModel());
        AnthropicRequest upstreamRequest = copyWithModel(request, config.translatedModelName);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-api-key", config.apiKey);
        headers.set("anthropic-version", "2023-06-01");

        HttpEntity<AnthropicRequest> entity = new HttpEntity<>(upstreamRequest, headers);

        try {
            ResponseEntity<AnthropicResponse> response = restTemplate.exchange(
                    config.baseUrl + "/v1/messages",
                    HttpMethod.POST,
                    entity,
                    AnthropicResponse.class
            );

            AnthropicResponse anthropicResponse = response.getBody();

            // 记录消耗
            if (anthropicResponse != null && anthropicResponse.getUsage() != null) {
                recordUsage(userId, config.translatedModelName,
                        anthropicResponse.getUsage().getInputTokens(),
                        anthropicResponse.getUsage().getOutputTokens());
            }

            return anthropicResponse;
        } catch (Exception e) {
            log.error("调用上游API失败: {}", e.getMessage());
            throw new RuntimeException("Failed to call upstream API: " + e.getMessage());
        }
    }

    /**
     * 流式调用代理
     */
    public void streamProxy(AnthropicRequest request, Long userId,
                            Consumer<AnthropicStreamChunk> onStart,
                            Consumer<AnthropicStreamChunk> onChunk,
                            Consumer<AnthropicStreamChunk> onComplete,
                            Consumer<String> onError) {

        UpstreamConfig config = getUpstreamConfig(request.getModel());
        AnthropicRequest upstreamRequest = copyWithModel(request, config.translatedModelName);

        try {
            URL url = new URL(config.baseUrl + "/v1/messages");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("x-api-key", config.apiKey);
            conn.setRequestProperty("anthropic-version", "2023-06-01");
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(300000);

            // 发送请求（使用翻译后的模型名）
            String requestBody = objectMapper.writeValueAsString(upstreamRequest);
            conn.getOutputStream().write(requestBody.getBytes(StandardCharsets.UTF_8));

            // 检查HTTP响应码
            int responseCode = conn.getResponseCode();
            if (responseCode != 200) {
                StringBuilder errorBody = new StringBuilder();
                try (BufferedReader errReader = new BufferedReader(
                        new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = errReader.readLine()) != null) {
                        errorBody.append(line);
                    }
                }
                onError.accept("Upstream API error: HTTP " + responseCode + " - " + errorBody.toString());
                return;
            }

            // 读取流式响应
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {

                String line;
                String eventType = null;
                Integer totalInputTokens = 0;
                Integer totalOutputTokens = 0;

                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("event: ")) {
                        eventType = line.substring(7).trim();
                    } else if (line.startsWith("data: ")) {
                        String data = line.substring(6).trim();

                        if ("message_start".equals(eventType)) {
                            JsonNode jsonNode = objectMapper.readTree(data);
                            JsonNode msgNode = jsonNode.path("message");

                            // 构建符合Anthropic规范的message_start事件
                            // 需要message字段包裹完整的消息对象
                            AnthropicStreamChunk.Message msg = AnthropicStreamChunk.Message.builder()
                                    .id(msgNode.path("id").asText())
                                    .type("message")
                                    .role("assistant")
                                    .content(java.util.Collections.emptyList())
                                    .model(config.translatedModelName)
                                    .stopReason(null)
                                    .stopSequence(null)
                                    .usage(AnthropicStreamChunk.Usage.builder()
                                            .inputTokens(0)
                                            .outputTokens(0)
                                            .build())
                                    .build();

                            AnthropicStreamChunk startChunk = AnthropicStreamChunk.builder()
                                    .type("message_start")
                                    .message(msg)
                                    .build();
                            onStart.accept(startChunk);

                        } else if ("content_block_delta".equals(eventType)) {
                            JsonNode jsonNode = objectMapper.readTree(data);
                            JsonNode deltaNode = jsonNode.path("delta");
                            String text = deltaNode.path("text").asText("");
                            int index = jsonNode.path("index").asInt(0);
                            if (!text.isEmpty()) {
                                AnthropicStreamChunk chunk = AnthropicStreamChunk.builder()
                                        .type("content_block_delta")
                                        .index(index)
                                        .delta(AnthropicStreamChunk.Delta.builder()
                                                .type("text_delta")
                                                .text(text)
                                                .build())
                                        .build();
                                onChunk.accept(chunk);
                            }

                        } else if ("message_delta".equals(eventType)) {
                            JsonNode jsonNode = objectMapper.readTree(data);
                            JsonNode usage = jsonNode.path("usage");
                            if (usage != null) {
                                totalOutputTokens = usage.path("output_tokens").asInt(0);
                            }

                        } else if ("message_stop".equals(eventType)) {
                            AnthropicStreamChunk completeChunk = AnthropicStreamChunk.builder()
                                    .type("message_stop")
                                    .message(AnthropicStreamChunk.Message.builder()
                                            .usage(AnthropicStreamChunk.Usage.builder()
                                                    .inputTokens(totalInputTokens)
                                                    .outputTokens(totalOutputTokens)
                                                    .build())
                                            .build())
                                    .build();
                            onComplete.accept(completeChunk);

                            // 记录消耗
                            recordUsage(userId, config.translatedModelName, totalInputTokens, totalOutputTokens);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("流式调用上游API失败: {}", e.getMessage());
            onError.accept("Failed to call upstream API: " + e.getMessage());
        }
    }

    /**
     * 记录Token消耗
     */
    private void recordUsage(Long userId, String model, Integer inputTokens, Integer outputTokens) {
        try {
            int in = inputTokens != null ? inputTokens : 0;
            int out = outputTokens != null ? outputTokens : 0;
            BigDecimal cost = calculateCost(model, in, out);

            String description = String.format("Anthropic API: %s, input: %d, output: %d", model, in, out);
            walletService.consume(userId, cost, description);

            log.info("记录消耗: userId={}, model={}, in={}, out={}, cost={}", userId, model, in, out, cost);
        } catch (Exception e) {
            log.error("记录消耗失败: {}", e.getMessage());
        }
    }

    /**
     * 计算费用（按模型定价）
     */
    private BigDecimal calculateCost(String model, int inputTokens, int outputTokens) {
        try {
            String modelType = modelNameResolver.resolve(model);
            AiModelConfig config = modelRouter.getModelConfig(modelType);
            if (config.getPricePer1kInput() != null && config.getPricePer1kOutput() != null) {
                BigDecimal inputCost = config.getPricePer1kInput()
                        .multiply(BigDecimal.valueOf(inputTokens))
                        .divide(BigDecimal.valueOf(1000), 6, BigDecimal.ROUND_HALF_UP);
                BigDecimal outputCost = config.getPricePer1kOutput()
                        .multiply(BigDecimal.valueOf(outputTokens))
                        .divide(BigDecimal.valueOf(1000), 6, BigDecimal.ROUND_HALF_UP);
                return inputCost.add(outputCost);
            }
        } catch (Exception e) {
            log.warn("获取模型定价失败，使用默认价格: {}", e.getMessage());
        }
        // 回退：每token 0.00001元
        return BigDecimal.valueOf(inputTokens + outputTokens).multiply(BigDecimal.valueOf(0.00001));
    }

    /**
     * 上游配置（含模型名翻译）
     */
    private static class UpstreamConfig {
        final String baseUrl;
        final String apiKey;
        final String translatedModelName;

        UpstreamConfig(String baseUrl, String apiKey, String translatedModelName) {
            this.baseUrl = baseUrl;
            this.apiKey = apiKey;
            this.translatedModelName = translatedModelName;
        }
    }
}
