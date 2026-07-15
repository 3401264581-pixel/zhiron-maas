<template>
  <div class="models-container">
    <div class="models-header">
      <h2>模型广场</h2>
      <p class="subtitle">探索可用的AI模型，选择最适合您需求的模型</p>
    </div>

    <div class="filter-bar">
      <el-radio-group v-model="activeFilter" size="small">
        <el-radio-button label="">全部</el-radio-button>
        <el-radio-button label="deepseek">DeepSeek</el-radio-button>
        <el-radio-button label="openai">OpenAI</el-radio-button>
        <el-radio-button label="qwen">通义千问</el-radio-button>
        <el-radio-button label="zhipu">智谱AI</el-radio-button>
        <el-radio-button label="mimo">MiMo</el-radio-button>
      </el-radio-group>
    </div>

    <div v-loading="loading" class="models-grid">
      <div v-for="model in filteredModels" :key="model.id" class="model-card">
        <div class="model-header">
          <div class="model-icon" :style="{ background: getGradient(model.modelType) }">
            {{ getInitial(model.modelName) }}
          </div>
          <div class="model-meta">
            <h3 class="model-name">{{ model.modelName }}</h3>
            <el-tag :type="getTagType(model.modelType)" size="mini">
              {{ getTypeName(model.modelType) }}
            </el-tag>
          </div>
        </div>

        <p class="model-desc">{{ model.remark || getDefaultDesc(model.modelType) }}</p>

        <div class="model-specs">
          <div class="spec-item">
            <span class="spec-label">版本</span>
            <span class="spec-value">{{ model.modelVersion }}</span>
          </div>
          <div class="spec-item">
            <span class="spec-label">最大Token</span>
            <span class="spec-value">{{ formatTokens(model.maxTokens) }}</span>
          </div>
          <div class="spec-item">
            <span class="spec-label">温度</span>
            <span class="spec-value">{{ model.temperature }}</span>
          </div>
        </div>

        <div class="model-pricing">
          <div class="price-item">
            <span class="price-label">输入价格</span>
            <span class="price-value">{{ formatPrice(model.pricePer1kInput) }}<small>/1K tokens</small></span>
          </div>
          <div class="price-item">
            <span class="price-label">输出价格</span>
            <span class="price-value">{{ formatPrice(model.pricePer1kOutput) }}<small>/1K tokens</small></span>
          </div>
        </div>

        <el-button
          :type="isModelAllowed(model.modelType) ? 'primary' : 'info'"
          class="use-btn"
          :disabled="!isModelAllowed(model.modelType)"
          @click="goChat(model.modelType)"
        >
          {{ isModelAllowed(model.modelType) ? '立即使用' : '升级套餐' }}
        </el-button>
      </div>

      <div v-if="!loading && filteredModels.length === 0" class="empty-state">
        <i class="el-icon-box" />
        <p>暂无可用模型</p>
      </div>
    </div>
  </div>
</template>

<script>
import { getModelSquareList, getCurrentPlan } from '@/api/models'

export default {
  name: 'ModelSquare',
  data() {
    return {
      loading: false,
      models: [],
      activeFilter: '',
      currentPlan: null,
      allowedModels: []
    }
  },
  computed: {
    filteredModels() {
      if (!this.activeFilter) return this.models
      return this.models.filter(m => m.modelType === this.activeFilter)
    }
  },
  created() {
    this.fetchModels()
    this.loadUserPlan()
  },
  methods: {
    async fetchModels() {
      this.loading = true
      try {
        const res = await getModelSquareList()
        this.models = res.data || []
      } catch (e) {
        this.$message.error('获取模型列表失败')
      } finally {
        this.loading = false
      }
    },
    async loadUserPlan() {
      try {
        const res = await getCurrentPlan()
        this.currentPlan = res.data
        if (this.currentPlan && this.currentPlan.modelAccess) {
          this.allowedModels = this.currentPlan.modelAccess.split(',')
        }
      } catch (e) {
        // 获取套餐失败，不影响页面显示
      }
    },
    isModelAllowed(modelType) {
      // 如果没有套餐信息或modelAccess，允许所有模型
      if (!this.currentPlan || !this.currentPlan.modelAccess) return true
      return this.allowedModels.includes(modelType)
    },
    getGradient(type) {
      const gradients = {
        deepseek: 'linear-gradient(135deg, #6366f1, #8b5cf6)',
        openai: 'linear-gradient(135deg, #10b981, #059669)',
        qwen: 'linear-gradient(135deg, #f59e0b, #d97706)',
        zhipu: 'linear-gradient(135deg, #06b6d4, #0891b2)',
        mimo: 'linear-gradient(135deg, #ff6b00, #ff9500)'
      }
      return gradients[type] || 'linear-gradient(135deg, #94a3b8, #64748b)'
    },
    getInitial(name) {
      return name ? name.charAt(0).toUpperCase() : 'M'
    },
    getTagType(type) {
      const types = { deepseek: '', openai: 'success', qwen: 'warning', zhipu: 'info', mimo: 'danger' }
      return types[type] || ''
    },
    getTypeName(type) {
      const names = { deepseek: 'DeepSeek', openai: 'OpenAI', qwen: '通义千问', zhipu: '智谱AI', mimo: 'MiMo' }
      return names[type] || type
    },
    getDefaultDesc(type) {
      const descs = {
        deepseek: '深度求索大模型，具备强大的推理和代码能力，性价比极高。',
        openai: 'OpenAI GPT系列模型，业界领先的通用大语言模型。',
        qwen: '阿里云通义千问，中文理解能力出色，适合国内场景。',
        zhipu: '智谱AI GLM系列，国产自主可控大模型。',
        mimo: '小米MiMo大模型，轻量高效，适合快速响应场景。'
      }
      return descs[type] || '高性能AI大语言模型'
    },
    formatTokens(tokens) {
      if (!tokens) return '-'
      if (tokens >= 1000) return (tokens / 1000) + 'K'
      return tokens
    },
    formatPrice(price) {
      if (!price && price !== 0) return '-'
      return '¥' + Number(price).toFixed(4)
    },
    goChat(modelType) {
      this.$router.push({ path: '/ai/chat', query: { model: modelType } })
    }
  }
}
</script>

<style scoped>
.models-container {
  padding: 24px;
}

.models-header {
  margin-bottom: 24px;
}

.models-header h2 {
  margin: 0 0 8px;
  font-size: 24px;
  font-weight: 700;
  color: #1e293b;
}

.subtitle {
  margin: 0;
  font-size: 14px;
  color: #94a3b8;
}

.filter-bar {
  margin-bottom: 24px;
}

.filter-bar .el-radio-group >>> .el-radio-button__inner {
  border-radius: 8px !important;
  border: 1px solid #e2e8f0 !important;
  margin-right: 8px;
  font-weight: 500;
  box-shadow: none !important;
}

.filter-bar .el-radio-group >>> .el-radio-button__orig-radio:checked + .el-radio-button__inner {
  background: #6366f1;
  border-color: #6366f1 !important;
  color: #fff;
}

.models-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 20px;
}

.model-card {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
  transition: all 0.3s ease;
  display: flex;
  flex-direction: column;
}

.model-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 32px rgba(0, 0, 0, 0.1);
}

.model-header {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 16px;
}

.model-icon {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 20px;
  font-weight: 700;
  flex-shrink: 0;
}

.model-meta {
  flex: 1;
}

.model-name {
  margin: 0 0 6px;
  font-size: 17px;
  font-weight: 600;
  color: #1e293b;
}

.model-desc {
  font-size: 13px;
  color: #64748b;
  line-height: 1.6;
  margin: 0 0 16px;
  flex: 1;
}

.model-specs {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-bottom: 16px;
  padding: 12px;
  background: #f8fafc;
  border-radius: 10px;
}

.spec-item {
  text-align: center;
}

.spec-label {
  display: block;
  font-size: 11px;
  color: #94a3b8;
  margin-bottom: 4px;
}

.spec-value {
  font-size: 13px;
  font-weight: 600;
  color: #475569;
}

.model-pricing {
  display: flex;
  gap: 16px;
  margin-bottom: 16px;
}

.price-item {
  flex: 1;
  text-align: center;
  padding: 10px;
  background: #f0f9ff;
  border-radius: 8px;
}

.price-label {
  display: block;
  font-size: 11px;
  color: #64748b;
  margin-bottom: 4px;
}

.price-value {
  font-size: 15px;
  font-weight: 700;
  color: #1e293b;
}

.price-value small {
  font-size: 11px;
  font-weight: 400;
  color: #94a3b8;
}

.use-btn {
  width: 100%;
  border-radius: 10px;
  font-weight: 600;
  height: 40px;
}

.empty-state {
  grid-column: 1 / -1;
  text-align: center;
  padding: 80px 0;
  color: #94a3b8;
}

.empty-state i {
  font-size: 48px;
  margin-bottom: 16px;
}

.empty-state p {
  font-size: 15px;
}
</style>
