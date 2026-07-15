package com.zhiron.maas.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zhiron.maas.ai.entity.AiModelConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AiModelConfigMapper extends BaseMapper<AiModelConfig> {

    AiModelConfig selectByModelType(@Param("modelType") String modelType);
}
