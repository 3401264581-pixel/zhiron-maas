package com.zhiron.maas.ai.service;

import com.zhiron.maas.ai.dto.ChatRequest;
import com.zhiron.maas.ai.dto.ChatResponse;

public interface ChatService {

    /**
     * 统一Chat调用入口
     */
    ChatResponse chat(ChatRequest request);

    /**
     * 后置处理：Token统计、计费扣费、日志记录、历史保存
     * 供同步chat和流式streamChat共同调用
     */
    void postProcess(ChatRequest request, ChatResponse response);
}
