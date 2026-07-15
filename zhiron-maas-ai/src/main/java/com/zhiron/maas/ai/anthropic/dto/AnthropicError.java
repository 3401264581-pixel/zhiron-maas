package com.zhiron.maas.ai.anthropic.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnthropicError {

    private String type;
    private ErrorBody error;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ErrorBody {
        private String type;
        private String message;
    }

    public static AnthropicError of(String message, String type) {
        return AnthropicError.builder()
                .type("error")
                .error(ErrorBody.builder()
                        .type(type)
                        .message(message)
                        .build())
                .build();
    }
}
