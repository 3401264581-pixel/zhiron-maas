package com.zhiron.maas.ai.sentinel;

import com.alibaba.csp.sentinel.slots.block.RuleConstant;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRule;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRuleManager;
import com.alibaba.csp.sentinel.slots.block.flow.param.ParamFlowRule;
import com.alibaba.csp.sentinel.slots.block.flow.param.ParamFlowRuleManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;

/**
 * Sentinel限流规则配置
 * 三层限流：用户维度 + 模型维度 + 热点参数
 */
@Slf4j
@Component
public class FlowRuleConfig {

    /** 用户维度限流资源名 */
    public static final String RES_USER_CHAT = "aiChat_user";
    /** 模型维度限流资源名 */
    public static final String RES_MODEL_CHAT = "aiChat_model";
    /** 主资源名 */
    public static final String RES_AI_CHAT = "aiChat";

    @PostConstruct
    public void initFlowRules() {
        List<FlowRule> rules = new ArrayList<>();

        // ① 用户维度限流：10 QPS/用户
        FlowRule userRule = new FlowRule(RES_USER_CHAT);
        userRule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        userRule.setCount(10);
        userRule.setControlBehavior(RuleConstant.CONTROL_BEHAVIOR_DEFAULT);
        userRule.setStrategy(RuleConstant.STRATEGY_DIRECT);
        rules.add(userRule);

        // ② 模型维度限流：5 QPS/模型
        FlowRule modelRule = new FlowRule(RES_MODEL_CHAT);
        modelRule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        modelRule.setCount(5);
        modelRule.setControlBehavior(RuleConstant.CONTROL_BEHAVIOR_DEFAULT);
        rules.add(modelRule);

        FlowRuleManager.loadRules(rules);
        log.info("Sentinel限流规则加载完成: 用户维度={} QPS, 模型维度={} QPS", 10, 5);

        // ③ 热点参数限流：模型维度热点
        initParamFlowRules();
    }

    /**
     * 热点参数限流
     */
    private void initParamFlowRules() {
        ParamFlowRule paramRule = new ParamFlowRule(RES_AI_CHAT);
        paramRule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        paramRule.setCount(8);
        paramRule.setParamIdx(0); // 第一个参数(modelType)作为热点
        paramRule.setControlBehavior(RuleConstant.CONTROL_BEHAVIOR_DEFAULT);
        paramRule.setDurationInSec(1);

        ParamFlowRuleManager.loadRules(new ArrayList<>());
        ParamFlowRuleManager.loadRules(java.util.Collections.singletonList(paramRule));
        log.info("Sentinel热点参数规则加载完成: 单模型突发上限={} QPS", 8);
    }
}
