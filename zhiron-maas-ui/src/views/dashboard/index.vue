<template>
  <div class="dashboard-container">
    <!-- 欢迎区域 -->
    <div class="welcome-section glass-card">
      <div class="welcome-content">
        <h2>欢迎回来，{{ nickName }}</h2>
        <p>智融 MaaS 多模型聚合调度平台 · 让AI触手可及</p>
      </div>
      <div class="welcome-stats">
        <div class="ws-item">
          <span class="ws-value">¥{{ overview.walletBalance || '0.00' }}</span>
          <span class="ws-label">钱包余额</span>
          <el-button type="text" size="mini" @click="$router.push('/user/wallet')">充值</el-button>
        </div>
        <div class="ws-divider" />
        <div class="ws-item">
          <span class="ws-value">{{ formatTokens(overview.remainingQuota) }}</span>
          <span class="ws-label">剩余配额</span>
          <el-button type="text" size="mini" @click="$router.push('/ai/plan')">升级</el-button>
        </div>
      </div>
    </div>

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

    <!-- 快捷入口 -->
    <div class="quick-entry glass-card" style="margin-top: 20px;">
      <div class="section-header">
        <span class="section-title">快捷入口</span>
      </div>
      <div class="entry-grid">
        <div class="entry-item" @click="$router.push('/ai/chat')">
          <div class="entry-icon" style="background: linear-gradient(135deg, #6366f1, #8b5cf6);">
            <i class="el-icon-chat-dot-round" />
          </div>
          <span class="entry-label">AI 对话</span>
          <span class="entry-desc">多模型智能对话</span>
        </div>
        <div class="entry-item" @click="$router.push('/ai/models')">
          <div class="entry-icon" style="background: linear-gradient(135deg, #10b981, #059669);">
            <i class="el-icon-s-grid" />
          </div>
          <span class="entry-label">模型广场</span>
          <span class="entry-desc">浏览可用模型</span>
        </div>
        <div class="entry-item" @click="$router.push('/user/apikeys')">
          <div class="entry-icon" style="background: linear-gradient(135deg, #f59e0b, #d97706);">
            <i class="el-icon-key" />
          </div>
          <span class="entry-label">API Key</span>
          <span class="entry-desc">管理接口密钥</span>
        </div>
        <div class="entry-item" @click="$router.push('/user/wallet')">
          <div class="entry-icon" style="background: linear-gradient(135deg, #06b6d4, #0891b2);">
            <i class="el-icon-wallet" />
          </div>
          <span class="entry-label">我的钱包</span>
          <span class="entry-desc">余额充值管理</span>
        </div>
        <div class="entry-item" @click="$router.push('/ai/usage')">
          <div class="entry-icon" style="background: linear-gradient(135deg, #ec4899, #db2777);">
            <i class="el-icon-s-data" />
          </div>
          <span class="entry-label">用量统计</span>
          <span class="entry-desc">调用数据分析</span>
        </div>
        <div class="entry-item" @click="$router.push('/ai/plan')">
          <div class="entry-icon" style="background: linear-gradient(135deg, #8b5cf6, #7c3aed);">
            <i class="el-icon-s-goods" />
          </div>
          <span class="entry-label">套餐管理</span>
          <span class="entry-desc">查看升级套餐</span>
        </div>
      </div>
    </div>

    <!-- 趋势图 -->
    <div class="chart-section glass-card" style="margin-top: 20px;">
      <div class="section-header">
        <span class="section-title">近7天调用趋势</span>
        <span class="section-sub">实时数据</span>
      </div>
      <div ref="trendChart" style="height: 320px;" />
    </div>

    <!-- 系统信息 -->
    <div class="sys-info glass-card" style="margin-top: 20px;">
      <div class="section-header">
        <span class="section-title">系统信息</span>
      </div>
      <div class="info-grid">
        <div class="info-item">
          <span class="info-label">系统名称</span>
          <span class="info-value">智融 MaaS</span>
        </div>
        <div class="info-item">
          <span class="info-label">版本</span>
          <span class="info-value">v1.0.0</span>
        </div>
        <div class="info-item">
          <span class="info-label">技术栈</span>
          <span class="info-value">SpringBoot 2.7 + Vue2 + ElementUI</span>
        </div>
        <div class="info-item">
          <span class="info-label">在线模型</span>
          <span class="info-value">
            <span class="model-tags">
              <span class="model-tag" v-for="m in ['DeepSeek','OpenAI','通义千问','智谱','MiMo']" :key="m">{{ m }}</span>
            </span>
          </span>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { getOverview, getTrend } from '@/api/dashboard'

export default {
  name: 'Dashboard',
  data() {
    return {
      nickName: localStorage.getItem('nickName') || '用户',
      overview: {
        todayCalls: 0,
        todayTokens: 0,
        onlineModels: 0,
        activeUsers: 0,
        walletBalance: 0,
        remainingQuota: 0,
        monthCalls: 0
      },
      trend: { dates: [], callCounts: [], tokenCounts: [] },
      trendChart: null
    }
  },
  computed: {
    statCards() {
      return [
        {
          label: '今日调用',
          value: this.overview.todayCalls || 0,
          icon: 'el-icon-chat-dot-round',
          color: '#6366f1',
          gradient: 'linear-gradient(135deg, #6366f1, #818cf8)'
        },
        {
          label: '本月调用',
          value: this.overview.monthCalls || 0,
          icon: 'el-icon-date',
          color: '#10b981',
          gradient: 'linear-gradient(135deg, #10b981, #34d399)'
        },
        {
          label: '今日Token',
          value: this.formatTokens(this.overview.todayTokens),
          icon: 'el-icon-coin',
          color: '#f59e0b',
          gradient: 'linear-gradient(135deg, #f59e0b, #fbbf24)'
        },
        {
          label: '在线模型',
          value: this.overview.onlineModels || 0,
          icon: 'el-icon-cpu',
          color: '#06b6d4',
          gradient: 'linear-gradient(135deg, #06b6d4, #22d3ee)'
        }
      ]
    }
  },
  created() {
    this.loadData()
  },
  mounted() {
    this.initChart()
  },
  methods: {
    async loadData() {
      try {
        const [overviewRes, trendRes] = await Promise.all([getOverview(), getTrend()])
        this.overview = overviewRes.data
        this.trend = trendRes.data
        this.updateChart()
      } catch (e) {
        // API不可用时保持默认值
      }
    },
    async initChart() {
      const echarts = await import('echarts')
      this.trendChart = echarts.init(this.$refs.trendChart)
      this.updateChart()
      window.addEventListener('resize', () => { this.trendChart && this.trendChart.resize() })
    },
    updateChart() {
      if (!this.trendChart) return
      this.trendChart.setOption({
        tooltip: {
          trigger: 'axis',
          backgroundColor: '#ffffff',
          borderColor: '#e2e8f0',
          textStyle: { color: '#1e293b', fontSize: 12 },
          axisPointer: { lineStyle: { color: 'rgba(99, 102, 241, 0.2)' } }
        },
        legend: {
          data: ['调用次数', 'Token消耗'],
          top: 0,
          right: 0,
          textStyle: { color: '#64748b', fontSize: 12 }
        },
        grid: { left: '3%', right: '4%', bottom: '3%', top: '40px', containLabel: true },
        xAxis: {
          type: 'category',
          data: this.trend.dates,
          boundaryGap: false,
          axisLine: { lineStyle: { color: '#e2e8f0' } },
          axisLabel: { color: '#64748b', fontSize: 11 },
          axisTick: { show: false }
        },
        yAxis: [
          {
            type: 'value',
            name: '调用次数',
            position: 'left',
            nameTextStyle: { color: '#64748b', fontSize: 11 },
            axisLine: { show: false },
            axisLabel: { color: '#64748b', fontSize: 11 },
            splitLine: { lineStyle: { color: '#f1f5f9' } }
          },
          {
            type: 'value',
            name: 'Token消耗',
            position: 'right',
            nameTextStyle: { color: '#64748b', fontSize: 11 },
            axisLine: { show: false },
            axisLabel: { color: '#64748b', fontSize: 11 },
            splitLine: { show: false }
          }
        ],
        series: [
          {
            name: '调用次数',
            type: 'line',
            smooth: true,
            symbol: 'circle',
            symbolSize: 6,
            data: this.trend.callCounts,
            itemStyle: { color: '#6366f1' },
            lineStyle: { width: 2.5 },
            areaStyle: {
              color: {
                type: 'linear',
                x: 0, y: 0, x2: 0, y2: 1,
                colorStops: [
                  { offset: 0, color: 'rgba(99, 102, 241, 0.15)' },
                  { offset: 1, color: 'rgba(99, 102, 241, 0)' }
                ]
              }
            }
          },
          {
            name: 'Token消耗',
            type: 'line',
            smooth: true,
            symbol: 'circle',
            symbolSize: 6,
            yAxisIndex: 1,
            data: this.trend.tokenCounts,
            itemStyle: { color: '#06b6d4' },
            lineStyle: { width: 2.5 },
            areaStyle: {
              color: {
                type: 'linear',
                x: 0, y: 0, x2: 0, y2: 1,
                colorStops: [
                  { offset: 0, color: 'rgba(6, 182, 212, 0.1)' },
                  { offset: 1, color: 'rgba(6, 182, 212, 0)' }
                ]
              }
            }
          }
        ]
      })
    },
    formatTokens(val) {
      if (!val) return '0'
      if (val >= 10000) return (val / 10000).toFixed(1) + '万'
      return val.toString()
    }
  }
}
</script>

<style scoped>
.dashboard-container {
  padding: 24px;
  min-height: 100%;
}

/* 欢迎区域 */
.welcome-section {
  padding: 28px 32px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 50%, #a78bfa 100%);
  color: #fff;
  border-radius: 16px;
  margin-bottom: 20px;
}

.welcome-content h2 {
  margin: 0 0 8px;
  font-size: 22px;
  font-weight: 700;
}

.welcome-content p {
  margin: 0;
  font-size: 14px;
  opacity: 0.85;
}

.welcome-stats {
  display: flex;
  align-items: center;
  gap: 24px;
}

.ws-item {
  text-align: center;
}

.ws-value {
  display: block;
  font-size: 24px;
  font-weight: 700;
  font-family: 'JetBrains Mono', monospace;
}

.ws-label {
  display: block;
  font-size: 12px;
  opacity: 0.8;
  margin: 4px 0;
}

.ws-item .el-button {
  color: rgba(255,255,255,0.9) !important;
  font-size: 12px;
  padding: 0;
}

.ws-divider {
  width: 1px;
  height: 40px;
  background: rgba(255,255,255,0.3);
}

/* 统计卡片 */
.stat-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.stat-card {
  padding: 20px;
  display: flex;
  align-items: center;
  gap: 16px;
  position: relative;
  overflow: hidden;
  cursor: default;
}

.stat-accent {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 3px;
  background: var(--accent);
  border-radius: 0 3px 3px 0;
}

.stat-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  color: #fff;
  flex-shrink: 0;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.stat-info {
  flex: 1;
  min-width: 0;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  color: #1e293b;
  font-family: 'JetBrains Mono', 'Fira Code', monospace;
  line-height: 1.2;
}

.stat-label {
  font-size: 13px;
  color: #94a3b8;
  margin-top: 4px;
}

/* 快捷入口 */
.quick-entry {
  padding: 20px 24px;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.section-title {
  font-size: 15px;
  font-weight: 600;
  color: #1e293b;
}

.entry-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 16px;
}

.entry-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 20px 12px;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.2s ease;
  text-align: center;
}

.entry-item:hover {
  background: #f8fafc;
  transform: translateY(-2px);
}

.entry-icon {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  color: #fff;
  margin-bottom: 10px;
}

.entry-label {
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
  margin-bottom: 4px;
}

.entry-desc {
  font-size: 11px;
  color: #94a3b8;
}

/* 图表区域 */
.chart-section {
  padding: 20px 24px;
}

.section-sub {
  font-size: 12px;
  padding: 2px 10px;
  background: rgba(99, 102, 241, 0.08);
  border-radius: 20px;
  color: #6366f1;
}

/* 系统信息 */
.sys-info {
  padding: 20px 24px;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
}

.info-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  background: #f8fafc;
  border-radius: 10px;
}

.info-label {
  font-size: 13px;
  color: #94a3b8;
}

.info-value {
  font-size: 13px;
  color: #1e293b;
  font-weight: 500;
}

.model-tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.model-tag {
  padding: 2px 8px;
  background: rgba(99, 102, 241, 0.08);
  border-radius: 4px;
  font-size: 11px;
  color: #6366f1;
}
</style>
