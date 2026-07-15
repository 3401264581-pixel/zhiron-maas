package com.zhiron.maas.ai.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.zhiron.maas.ai.entity.AiModelConfig;
import com.zhiron.maas.ai.vo.ModelConfigVO;

public interface AiModelService extends IService<AiModelConfig> {

    /**
     * 分页查询模型列表
     */
    IPage<ModelConfigVO> listModels(int pageNum, int pageSize, String modelType, String status);

    /**
     * 新增模型配置
     */
    void addModel(AiModelConfig config);

    /**
     * 更新模型配置
     */
    void updateModel(AiModelConfig config);

    /**
     * 删除模型配置
     */
    void deleteModel(Long id);

    /**
     * 启停模型
     */
    void changeStatus(Long id, String status);
}
