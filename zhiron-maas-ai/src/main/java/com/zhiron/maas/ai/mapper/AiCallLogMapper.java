package com.zhiron.maas.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zhiron.maas.ai.entity.AiCallLog;
import com.zhiron.maas.ai.vo.ModelStatsVO;
import com.zhiron.maas.ai.vo.UserStatsVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AiCallLogMapper extends BaseMapper<AiCallLog> {

    BigDecimal selectTotalCostByUserId(@Param("userId") Long userId,
                                       @Param("startTime") LocalDateTime startTime,
                                       @Param("endTime") LocalDateTime endTime);

    Long selectTotalTokensByModelType(@Param("modelType") String modelType,
                                      @Param("startTime") LocalDateTime startTime,
                                      @Param("endTime") LocalDateTime endTime);

    List<ModelStatsVO> selectModelStats();

    List<UserStatsVO> selectUserTop10();

    List<java.util.Map<String, Object>> selectDailyTrend(@Param("days") int days);
}
