package com.zhiron.maas.ai.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.zhiron.maas.ai.dto.LogQueryRequest;
import com.zhiron.maas.ai.vo.CallLogVO;
import com.zhiron.maas.ai.vo.LogStatsVO;
import com.zhiron.maas.ai.vo.ModelStatsVO;
import com.zhiron.maas.ai.vo.UserStatsVO;

import java.util.List;

public interface CallLogService {

    IPage<CallLogVO> listLogs(LogQueryRequest request);

    LogStatsVO getTodayStats();

    List<ModelStatsVO> getModelStats();

    List<UserStatsVO> getUserTop10();
}
