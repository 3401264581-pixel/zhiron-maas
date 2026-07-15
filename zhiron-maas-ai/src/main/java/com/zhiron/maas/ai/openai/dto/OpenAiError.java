package com.zhiron.maas.ai.openai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * OpenAI 标准错误格式
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OpenAiError {

    private ErrorBody error;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ErrorBody {
        private String message;
        private String type;
        private String code;
    }

    public static OpenAiError of(String message, String type) {
        return OpenAiError.builder()
                .error(ErrorBody.builder()
                        .message(message)
                        .type(type)
                        .build())
                .build();
    }

    public static OpenAiError of(String message, String type, String code) {
        return OpenAiError.builder()
                .error(ErrorBody.builder()
                        .message(message)
                        .type(type)
                        .code(code)
                        .build())
                .build();
    }
}
