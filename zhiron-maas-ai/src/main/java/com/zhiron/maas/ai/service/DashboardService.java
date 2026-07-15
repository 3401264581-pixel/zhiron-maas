package com.zhiron.maas.ai.service;

import com.zhiron.maas.ai.vo.DashboardOverviewVO;
import com.zhiron.maas.ai.vo.DashboardTrendVO;

public interface DashboardService {

    DashboardOverviewVO getOverview();

    DashboardTrendVO getTrend();
}
