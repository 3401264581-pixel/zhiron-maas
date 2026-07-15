<template>
  <div class="page-container">
    <!-- 统计卡片 -->
    <div class="stat-cards stagger-children">
      <div v-for="(card, index) in statCards" :key="index" class="stat-card glass-card card-enter" :style="{ '--accent': card.color }">
        <div class="stat-accent" />
        <div class="stat-icon" :style="{ background: card.gradient }">
          <i :class="card.icon" />
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ card.value }}</div>
          <div class="stat-label">{{ card.label }}</div>
        </div>
      </div>
    </div>

    <!-- 图表 -->
    <div class="chart-row">
      <div class="chart-card glass-card">
        <div class="section-header"><span class="section-title">模型调用占比</span></div>
        <div ref="modelChart" style="height:280px" />
      </div>
      <div class="chart-card glass-card">
        <div class="section-header"><span class="section-title">用户调用排行 Top10</span></div>
        <div ref="userChart" style="height:280px" />
      </div>
    </div>

    <!-- 查询条件 -->
    <div class="filter-bar glass-card">
      <el-form :inline="true" :model="queryParams" class="filter-form">
        <el-form-item label="模型类型">
          <el-select v-model="queryParams.modelType" placeholder="全部" clearable size="small" style="width:140px">
            <el-option label="DeepSeek" value="deepseek" />
            <el-option label="OpenAI" value="openai" />
            <el-option label="通义千问" value="qwen" />
            <el-option label="智谱" value="zhipu" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="全部" clearable size="small" style="width:120px">
            <el-option label="成功" value="1" />
            <el-option label="失败" value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间范围">
          <el-date-picker v-model="dateRange" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" size="small" value-format="yyyy-MM-dd HH:mm:ss" :default-time="['00:00:00', '23:59:59']" style="width:340px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" size="small" @click="handleQuery">查询</el-button>
          <el-button icon="el-icon-refresh" size="small" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 数据表格 -->
    <div class="table-card glass-card">
      <div class="table-toolbar">
        <span class="section-title">调用日志</span>
        <el-button type="primary" plain icon="el-icon-download" size="small" disabled>导出Excel</el-button>
      </div>

      <el-table v-loading="loading" :data="logList" stripe>
        <el-table-column prop="requestId" label="请求ID" width="160" show-overflow-tooltip />
        <el-table-column prop="modelType" label="模型" width="110" align="center">
          <template slot-scope="scope">
            <el-tag size="small" :type="modelTagType(scope.row.modelType)">{{ scope.row.modelType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="modelName" label="模型名称" width="130" />
        <el-table-column prop="promptTokens" label="输入Token" width="100" align="right" />
        <el-table-column prop="completionTokens" label="输出Token" width="100" align="right" />
        <el-table-column prop="totalTokens" label="总Token" width="100" align="right" sortable />
        <el-table-column prop="costAmount" label="费用(元)" width="100" align="right" sortable />
        <el-table-column prop="durationMs" label="耗时(ms)" width="100" align="right" sortable />
        <el-table-column prop="status" label="状态" width="80" align="center">
          <template slot-scope="scope">
            <el-tag :type="scope.row.status === '1' ? 'success' : 'danger'" size="small">
              {{ scope.row.status === '1' ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="请求时间" width="170" sortable />
        <el-table-column label="操作" width="80" align="center" fixed="right">
          <template slot-scope="scope">
            <el-button type="text" size="small" @click="handleDetail(scope.row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pagination" :current-page="queryParams.pageNum" :page-sizes="[10, 20, 50, 100]" :page-size="queryParams.pageSize" :total="total" layout="total, sizes, prev, pager, next, jumper" @size-change="handleSizeChange" @current-change="handleCurrentChange" />
    </div>

    <!-- 详情弹窗 -->
    <el-dialog title="日志详情" :visible.sync="detailVisible" width="700px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="请求ID">{{ detail.requestId }}</el-descriptions-item>
        <el-descriptions-item label="用户ID">{{ detail.userId }}</el-descriptions-item>
        <el-descriptions-item label="模型类型">{{ detail.modelType }}</el-descriptions-item>
        <el-descriptions-item label="模型名称">{{ detail.modelName }}</el-descriptions-item>
        <el-descriptions-item label="输入Token">{{ detail.promptTokens }}</el-descriptions-item>
        <el-descriptions-item label="输出Token">{{ detail.completionTokens }}</el-descriptions-item>
        <el-descriptions-item label="总Token">{{ detail.totalTokens }}</el-descriptions-item>
        <el-descriptions-item label="费用">{{ detail.costAmount }} 元</el-descriptions-item>
        <el-descriptions-item label="耗时">{{ detail.durationMs }} ms</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="detail.status === '1' ? 'success' : 'danger'" size="small">{{ detail.status === '1' ? '成功' : '失败' }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="请求时间" :span="2">{{ detail.createTime }}</el-descriptions-item>
        <el-descriptions-item label="输入内容" :span="2"><div class="detail-text">{{ detail.prompt }}</div></el-descriptions-item>
        <el-descriptions-item label="输出内容" :span="2"><div class="detail-text">{{ detail.response }}</div></el-descriptions-item>
        <el-descriptions-item v-if="detail.errorMsg" label="错误信息" :span="2"><div class="detail-text" style="color:#f56c6c">{{ detail.errorMsg }}</div></el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script>
import { listLogs, getTodayStats, getModelStats, getUserTop10 } from '@/api/log'

export default {
  name: 'AiLog',
  data() {
    return {
      loading: false, logList: [], total: 0,
      queryParams: { pageNum: 1, pageSize: 10, modelType: '', status: '' },
      dateRange: [],
      stats: { todayCalls: 0, todayTokens: 0, todayCost: 0, successRate: 100 },
      detailVisible: false, detail: {}, modelChart: null, userChart: null
    }
  },
  computed: {
    statCards() {
      return [
        { label: '今日调用', value: this.stats.todayCalls, icon: 'el-icon-phone-outline', color: '#6366f1', gradient: 'linear-gradient(135deg, #6366f1, #818cf8)' },
        { label: '今日Token', value: this.formatTokens(this.stats.todayTokens), icon: 'el-icon-coin', color: '#f59e0b', gradient: 'linear-gradient(135deg, #f59e0b, #fbbf24)' },
        { label: '今日费用', value: (this.stats.todayCost || 0) + ' 元', icon: 'el-icon-money', color: '#06b6d4', gradient: 'linear-gradient(135deg, #06b6d4, #22d3ee)' },
        { label: '成功率', value: (this.stats.successRate || 100) + '%', icon: 'el-icon-circle-check', color: '#10b981', gradient: 'linear-gradient(135deg, #10b981, #34d399)' }
      ]
    }
  },
  created() { this.getList(); this.getStats() },
  mounted() { this.loadCharts() },
  methods: {
    async getList() {
      this.loading = true
      try {
        if (this.dateRange && this.dateRange.length === 2) { this.queryParams.startTime = this.dateRange[0]; this.queryParams.endTime = this.dateRange[1] }
        else { this.queryParams.startTime = ''; this.queryParams.endTime = '' }
        const res = await listLogs(this.queryParams); this.logList = res.data.records; this.total = res.data.total
      } finally { this.loading = false }
    },
    async getStats() { try { const res = await getTodayStats(); this.stats = res.data } catch (e) {} },
    async loadCharts() {
      const echarts = await import('echarts')
      const lightTooltip = { backgroundColor: '#ffffff', borderColor: '#e2e8f0', textStyle: { color: '#1e293b', fontSize: 12 } }
      const colors = ['#6366f1', '#10b981', '#f59e0b', '#06b6d4']

      this.modelChart = echarts.init(this.$refs.modelChart)
      try {
        const res = await getModelStats(); const data = res.data || []
        this.modelChart.setOption({
          tooltip: { ...lightTooltip, trigger: 'item', formatter: '{b}: {c}次 ({d}%)' },
          legend: { bottom: 0, textStyle: { color: '#64748b', fontSize: 12 } },
          color: colors,
          series: [{ type: 'pie', radius: ['40%', '65%'], center: ['50%', '45%'], label: { color: '#475569', fontSize: 11, formatter: '{b}\n{d}%' }, data: data.map(d => ({ name: d.modelType, value: d.callCount })), itemStyle: { borderColor: '#fff', borderWidth: 2 } }]
        })
      } catch (e) { this.modelChart.setOption({ title: { text: '暂无数据', left: 'center', top: 'center', textStyle: { color: '#94a3b8', fontSize: 14 } } }) }

      this.userChart = echarts.init(this.$refs.userChart)
      try {
        const res = await getUserTop10(); const data = res.data || []
        this.userChart.setOption({
          tooltip: { ...lightTooltip, trigger: 'axis' },
          grid: { left: '3%', right: '4%', bottom: '10%', top: '10%', containLabel: true },
          xAxis: { type: 'category', data: data.map(d => d.username), axisLabel: { color: '#64748b', fontSize: 11, rotate: 30 }, axisLine: { lineStyle: { color: '#e2e8f0' } }, axisTick: { show: false } },
          yAxis: { type: 'value', name: '调用次数', nameTextStyle: { color: '#64748b', fontSize: 11 }, axisLabel: { color: '#64748b', fontSize: 11 }, axisLine: { show: false }, splitLine: { lineStyle: { color: '#f1f5f9' } } },
          series: [{ type: 'bar', data: data.map(d => d.callCount), barWidth: '50%', itemStyle: { borderRadius: [4, 4, 0, 0], color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color: '#818cf8' }, { offset: 1, color: 'rgba(99,102,241,0.3)' }] } } }]
        })
      } catch (e) { this.userChart.setOption({ title: { text: '暂无数据', left: 'center', top: 'center', textStyle: { color: '#94a3b8', fontSize: 14 } } }) }

      window.addEventListener('resize', () => { this.modelChart && this.modelChart.resize(); this.userChart && this.userChart.resize() })
    },
    handleQuery() { this.queryParams.pageNum = 1; this.getList() },
    handleReset() { this.queryParams = { pageNum: 1, pageSize: 10, modelType: '', status: '' }; this.dateRange = []; this.getList() },
    handleSizeChange(val) { this.queryParams.pageSize = val; this.getList() },
    handleCurrentChange(val) { this.queryParams.pageNum = val; this.getList() },
    handleDetail(row) { this.detail = { ...row }; this.detailVisible = true },
    modelTagType(type) { const map = { deepseek: '', openai: 'success', qwen: 'warning', zhipu: 'info' }; return map[type] || '' },
    formatTokens(val) { if (!val) return '0'; if (val >= 10000) return (val / 10000).toFixed(1) + '万'; return val.toString() }
  }
}
</script>

<style scoped>
.page-container { padding: 24px; }
.stat-cards { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 16px; }
.stat-card { padding: 20px; display: flex; align-items: center; gap: 16px; position: relative; overflow: hidden; }
.stat-accent { position: absolute; left: 0; top: 0; bottom: 0; width: 3px; background: var(--accent); border-radius: 0 3px 3px 0; }
.stat-icon { width: 44px; height: 44px; border-radius: 10px; display: flex; align-items: center; justify-content: center; font-size: 20px; color: #fff; flex-shrink: 0; }
.stat-info { flex: 1; }
.stat-value { font-size: 24px; font-weight: 700; color: #1e293b; font-family: 'JetBrains Mono', monospace; line-height: 1.2; }
.stat-label { font-size: 12px; color: #94a3b8; margin-top: 4px; }
.chart-row { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-bottom: 16px; }
.chart-card { padding: 20px; }
.section-header { margin-bottom: 12px; }
.section-title { font-size: 14px; font-weight: 600; color: #1e293b; }
.filter-bar { padding: 16px 20px; margin-bottom: 16px; }
.table-card { padding: 20px; }
.table-toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.pagination { margin-top: 16px; text-align: right; }
.detail-text { max-height: 150px; overflow-y: auto; white-space: pre-wrap; word-break: break-all; font-size: 13px; line-height: 1.6; }
</style>
