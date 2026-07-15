package com.zhiron.maas.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zhiron.maas.ai.entity.AiModelConfig;
import com.zhiron.maas.ai.exception.BizException;
import com.zhiron.maas.ai.mapper.AiModelConfigMapper;
import com.zhiron.maas.ai.service.router.ModelRouter;
import com.zhiron.maas.ai.vo.ModelConfigVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AiModelServiceImpl extends ServiceImpl<AiModelConfigMapper, AiModelConfig> implements AiModelService {

    private final ModelRouter modelRouter;

    @Override
    public IPage<ModelConfigVO> listModels(int pageNum, int pageSize, String modelType, String status) {
        LambdaQueryWrapper<AiModelConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(modelType), AiModelConfig::getModelType, modelType);
        wrapper.eq(StringUtils.hasText(status), AiModelConfig::getStatus, status);
        wrapper.orderByDesc(AiModelConfig::getCreateTime);

        IPage<AiModelConfig> page = this.page(new Page<>(pageNum, pageSize), wrapper);

        // 转换为VO（隐藏apiKey）
        IPage<ModelConfigVO> voPage = page.convert(config -> {
            ModelConfigVO vo = new ModelConfigVO();
            BeanUtils.copyProperties(config, vo);
            return vo;
        });
        return voPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addModel(AiModelConfig config) {
        // 校验同类型模型是否已存在
        LambdaQueryWrapper<AiModelConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AiModelConfig::getModelType, config.getModelType());
        wrapper.eq(AiModelConfig::getStatus, "1");
        if (this.count(wrapper) > 0) {
            throw new BizException("该模型类型已有启用配置，请先停用后再新增");
        }
        this.save(config);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateModel(AiModelConfig config) {
        if (config.getId() == null) {
            throw new BizException("模型ID不能为空");
        }
        this.updateById(config);
        // 清除缓存
        modelRouter.evictCache(config.getModelType());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteModel(Long id) {
        AiModelConfig config = this.getById(id);
        if (config == null) {
            throw new BizException("模型配置不存在");
        }
        this.removeById(id);
        modelRouter.evictCache(config.getModelType());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id, String status) {
        AiModelConfig config = this.getById(id);
        if (config == null) {
            throw new BizException("模型配置不存在");
        }
        config.setStatus(status);
        this.updateById(config);
        modelRouter.evictCache(config.getModelType());
    }
}
