<template>
  <div class="usage-container">
    <!-- 统计卡片 -->
    <div class="stats-grid">
      <div class="stat-card">
        <div class="stat-icon today">
          <i class="el-icon-time"></i>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.todayCalls || 0 }}</div>
          <div class="stat-label">今日调用</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon week">
          <i class="el-icon-date"></i>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.weekCalls || 0 }}</div>
          <div class="stat-label">本周调用</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon month">
          <i class="el-icon-calendar"></i>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.monthCalls || 0 }}</div>
          <div class="stat-label">本月调用</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon total">
          <i class="el-icon-s-data"></i>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.totalCalls || 0 }}</div>
          <div class="stat-label">总调用次数</div>
        </div>
      </div>
    </div>

    <!-- 图表区域 -->
    <el-row :gutter="24">
      <el-col :span="16">
        <div class="chart-card">
          <h3>近7天调用趋势</h3>
          <div class="chart-container">
            <div class="trend-chart">
              <div v-for="(item, index) in stats.trend" :key="index" class="trend-bar">
                <div class="bar-wrapper">
                  <div class="bar" :style="{ height: getBarHeight(item.count) + '%' }"></div>
                </div>
                <div class="bar-label">{{ formatDate(item.date) }}</div>
                <div class="bar-value">{{ item.count }}</div>
              </div>
            </div>
          </div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="chart-card">
          <h3>模型调用占比</h3>
          <div class="model-stats">
            <div v-for="item in stats.modelStats" :key="item.model" class="model-item">
              <div class="model-info">
                <span class="model-name">{{ getModelName(item.model) }}</span>
                <span class="model-count">{{ item.count }}次</span>
              </div>
              <el-progress
                :percentage="getPercentage(item.count)"
                :color="getModelColor(item.model)"
                :show-text="false"
              />
            </div>
            <div v-if="!stats.modelStats || stats.modelStats.length === 0" class="empty-models">
              暂无数据
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 调用记录 -->
    <div class="records-card">
      <h3>最近调用记录</h3>
      <el-table :data="records" v-loading="loading" style="width: 100%">
        <el-table-column prop="createTime" label="时间" width="180" />
        <el-table-column prop="modelType" label="模型" width="120">
          <template slot-scope="{ row }">
            <el-tag :type="getModelTagType(row.modelType)" size="small">
              {{ getModelName(row.modelType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="totalTokens" label="Token数" width="120" />
        <el-table-column prop="durationMs" label="耗时" width="100">
          <template slot-scope="{ row }">
            {{ row.durationMs }}ms
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template slot-scope="{ row }">
            <el-tag :type="row.status === '1' ? 'success' : 'danger'" size="small">
              {{ row.status === '1' ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="prompt" label="问题" show-overflow-tooltip />
      </el-table>
    </div>
  </div>
</template>

<script>
import { getUsageStats, getUsageRecords } from '@/api/usage'

export default {
  name: 'Usage',
  data() {
    return {
      stats: {},
      records: [],
      loading: false,
      maxCount: 1
    }
  },
  created() {
    this.fetchStats()
    this.fetchRecords()
  },
  methods: {
    async fetchStats() {
      try {
        const res = await getUsageStats()
        this.stats = res.data
        if (this.stats.trend) {
          this.maxCount = Math.max(...this.stats.trend.map(i => i.count), 1)
        }
      } catch (e) {
        this.$message.error('获取统计失败')
      }
    },
    async fetchRecords() {
      this.loading = true
      try {
        const res = await getUsageRecords()
        this.records = res.data || []
      } catch (e) {
        this.$message.error('获取记录失败')
      } finally {
        this.loading = false
      }
    },
    getBarHeight(count) {
      return (count / this.maxCount) * 100
    },
    formatDate(dateStr) {
      const parts = dateStr.split('-')
      return parts[1] + '/' + parts[2]
    },
    getModelName(type) {
      const names = {
        deepseek: 'DeepSeek',
        openai: 'OpenAI',
        qwen: '通义千问',
        zhipu: '智谱AI',
        mimo: 'MiMo'
      }
      return names[type] || type
    },
    getModelColor(type) {
      const colors = {
        deepseek: '#6366f1',
        openai: '#10b981',
        qwen: '#f59e0b',
        zhipu: '#06b6d4',
        mimo: '#ff6b00'
      }
      return colors[type] || '#94a3b8'
    },
    getModelTagType(type) {
      const types = {
        deepseek: '',
        openai: 'success',
        qwen: 'warning',
        zhipu: 'info',
        mimo: 'danger'
      }
      return types[type] || ''
    },
    getPercentage(count) {
      const total = this.stats.totalCalls || 1
      return Math.round((count / total) * 100)
    }
  }
}
</script>

<style scoped>
.usage-container {
  padding: 24px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
  margin-bottom: 24px;
}

.stat-card {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  display: flex;
  align-items: center;
  gap: 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}

.stat-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
}

.stat-icon.today {
  background: rgba(99, 102, 241, 0.1);
  color: #6366f1;
}

.stat-icon.week {
  background: rgba(16, 185, 129, 0.1);
  color: #10b981;
}

.stat-icon.month {
  background: rgba(245, 158, 11, 0.1);
  color: #f59e0b;
}

.stat-icon.total {
  background: rgba(6, 182, 212, 0.1);
  color: #06b6d4;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  color: #1e293b;
}

.stat-label {
  font-size: 13px;
  color: #94a3b8;
  margin-top: 4px;
}

.chart-card {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
  margin-bottom: 24px;
}

.chart-card h3 {
  margin: 0 0 20px;
  font-size: 16px;
  color: #1e293b;
}

.trend-chart {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  height: 200px;
  padding: 0 10px;
}

.trend-bar {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
}

.bar-wrapper {
  width: 40px;
  height: 160px;
  background: #f1f5f9;
  border-radius: 8px;
  display: flex;
  align-items: flex-end;
  overflow: hidden;
}

.bar {
  width: 100%;
  background: linear-gradient(180deg, #6366f1, #8b5cf6);
  border-radius: 8px;
  transition: height 0.5s ease;
  min-height: 4px;
}

.bar-label {
  font-size: 12px;
  color: #94a3b8;
}

.bar-value {
  font-size: 12px;
  font-weight: 600;
  color: #475569;
}

.model-stats {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.model-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.model-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.model-name {
  font-size: 14px;
  color: #475569;
}

.model-count {
  font-size: 13px;
  color: #94a3b8;
}

.empty-models {
  text-align: center;
  padding: 40px 0;
  color: #94a3b8;
}

.records-card {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}

.records-card h3 {
  margin: 0 0 16px;
  font-size: 16px;
  color: #1e293b;
}
</style>
