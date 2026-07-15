package com.zhiron.maas.ai.service.factory;

import com.zhiron.maas.ai.exception.BizException;
import com.zhiron.maas.ai.service.strategy.ModelStrategy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 模型策略工厂 — 根据modelType获取对应策略实现
 */
@Slf4j
@Component
public class ModelFactory {

    private final Map<String, ModelStrategy> strategyMap = new ConcurrentHashMap<>();

    public ModelFactory(List<ModelStrategy> strategies) {
        for (ModelStrategy strategy : strategies) {
            strategyMap.put(strategy.getModelType(), strategy);
            log.info("注册模型策略: {}", strategy.getModelType());
        }
    }

    /**
     * 获取模型策略
     *
     * @param modelType 模型类型
     * @return 策略实现
     */
    public ModelStrategy getStrategy(String modelType) {
        ModelStrategy strategy = strategyMap.get(modelType);
        if (strategy == null) {
            throw new BizException("不支持的模型类型: " + modelType);
        }
        return strategy;
    }

    /**
     * 判断是否支持该模型类型
     */
    public boolean supports(String modelType) {
        return strategyMap.containsKey(modelType);
    }
}
