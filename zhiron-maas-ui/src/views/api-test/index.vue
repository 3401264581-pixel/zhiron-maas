<template>
  <div class="api-test-container">
    <div class="page-header">
      <div>
        <h2>API 调试工具</h2>
        <p>使用您的 API Key 测试 AI 模型调用</p>
      </div>
      <div v-if="planName" class="plan-badge">
        <i class="el-icon-s-goods"></i>
        当前套餐：{{ planName }}
      </div>
    </div>

    <div class="test-layout">
      <!-- 左侧配置区 -->
      <div class="config-panel">
        <div class="panel-card">
          <h3>API Key</h3>
          <el-input
            v-model="apiKey"
            placeholder="输入您的 API Key (sk-xxx)"
            show-password
            size="medium"
          >
            <el-button slot="append" @click="validateKey" :loading="validating">验证</el-button>
          </el-input>
          <div v-if="keyInfo" class="key-info">
            <el-tag type="success" size="small">有效</el-tag>
            <span>剩余配额: {{ keyInfo.remainingQuota?.toLocaleString() }} tokens</span>
          </div>
        </div>

        <div class="panel-card">
          <h3>模型选择</h3>
          <el-select v-model="selectedModel" placeholder="选择模型" style="width: 100%" @change="onModelChange">
            <el-option
              v-for="model in models"
              :key="model.id"
              :label="model.id"
              :value="model.id"
              :disabled="model._restricted"
            >
              <span>{{ model.id }}</span>
              <el-tag v-if="model._restricted" size="mini" type="info" style="margin-left: 8px">需升级</el-tag>
              <el-tag v-else size="mini" type="success" style="margin-left: 8px">可用</el-tag>
            </el-option>
          </el-select>
          <div v-if="models.length === 0" class="load-models">
            <el-button type="text" size="small" @click="loadModels" :loading="loadingModels">
              加载模型列表
            </el-button>
          </div>
          <div v-if="allowedModelTypes.length > 0" class="model-access-info">
            <span class="access-label">当前套餐可用：</span>
            <el-tag v-for="t in allowedModelTypes" :key="t" size="mini" type="success" style="margin: 2px">{{ modelTypeNames[t] || t }}</el-tag>
          </div>
        </div>

        <div class="panel-card">
          <h3>系统提示词</h3>
          <el-input
            v-model="systemPrompt"
            type="textarea"
            :rows="3"
            placeholder="可选：设置 AI 的角色和行为..."
          />
        </div>

        <div class="panel-card">
          <h3>用户消息</h3>
          <el-input
            v-model="userMessage"
            type="textarea"
            :rows="5"
            placeholder="输入您想问的问题..."
          />
        </div>

        <div class="panel-card">
          <h3>参数设置</h3>
          <div class="param-row">
            <span>流式输出</span>
            <el-switch v-model="streamMode" />
          </div>
          <div class="param-row">
            <span>Temperature</span>
            <el-slider v-model="temperature" :min="0" :max="2" :step="0.1" show-input size="small" />
          </div>
          <div class="param-row">
            <span>Max Tokens</span>
            <el-input-number v-model="maxTokens" :min="100" :max="8192" :step="100" size="small" />
          </div>
        </div>

        <el-button
          type="primary"
          class="send-btn"
          @click="sendRequest"
          :loading="sending"
          :disabled="!apiKey || !selectedModel || !userMessage"
        >
          <i class="el-icon-s-promotion"></i> 发送请求
        </el-button>
        <el-button v-if="sending && streamMode" type="danger" size="medium" @click="stopStream">
          停止生成
        </el-button>
      </div>

      <!-- 右侧响应区 -->
      <div class="response-panel">
        <div class="panel-card response-card">
          <div class="response-header">
            <h3>响应结果</h3>
            <div class="response-actions">
              <span v-if="streaming" class="streaming-indicator">
                <i class="el-icon-loading"></i> 生成中...
              </span>
              <span v-if="usage" class="usage-info">
                Tokens: {{ usage.total_tokens }} ({{ usage.prompt_tokens }} + {{ usage.completion_tokens }})
              </span>
              <el-button type="text" size="small" @click="clearResponse">清空</el-button>
            </div>
          </div>
          <div class="response-content" ref="responseContent">
            <pre v-if="responseContent">{{ responseContent }}</pre>
            <div v-else-if="sending && !streamMode" class="loading-state">
              <i class="el-icon-loading"></i> 请求中...
            </div>
            <div v-else class="empty-state">
              <i class="el-icon-chat-dot-round"></i>
              <p>发送请求后，响应内容将显示在这里</p>
            </div>
          </div>
        </div>

        <!-- 请求/响应详情 -->
        <div class="panel-card detail-card" v-if="requestDetail">
          <el-collapse>
            <el-collapse-item title="请求详情" name="request">
              <pre>{{ requestDetail }}</pre>
            </el-collapse-item>
            <el-collapse-item title="响应详情" name="response" v-if="responseDetail">
              <pre>{{ responseDetail }}</pre>
            </el-collapse-item>
          </el-collapse>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { testKey } from '@/api/apikey'
import axios from 'axios'

export default {
  name: 'ApiTest',
  data() {
    return {
      apiKey: '',
      keyInfo: null,
      validating: false,
      models: [],
      loadingModels: false,
      selectedModel: '',
      systemPrompt: '',
      userMessage: '你好，请介绍一下你自己。',
      streamMode: true,
      temperature: 0.7,
      maxTokens: 2048,
      sending: false,
      streaming: false,
      responseContent: '',
      usage: null,
      requestDetail: null,
      responseDetail: null,
      abortController: null,
      allowedModelTypes: [],
      planName: '',
      modelTypeNames: {
        deepseek: 'DeepSeek',
        openai: 'OpenAI',
        qwen: '通义千问',
        zhipu: '智谱AI',
        mimo: 'MiMo'
      }
    }
  },
  computed: {
    baseUrl() {
      return window.location.origin + '/api/v1'
    }
  },
  methods: {
    async validateKey() {
      if (!this.apiKey) {
        this.$message.warning('请输入 API Key')
        return
      }
      this.validating = true
      try {
        const res = await testKey(this.apiKey)
        this.keyInfo = res.data
        if (res.data.valid) {
          this.$message.success('API Key 有效')
          this.loadModels()
        } else {
          this.$message.error('API Key 无效')
        }
      } catch (e) {
        this.$message.error('验证失败')
        this.keyInfo = null
      } finally {
        this.validating = false
      }
    },
    async loadModels() {
      if (!this.apiKey) return
      this.loadingModels = true
      try {
        // 并行加载模型列表和用户套餐权限
        const [modelsRes, accessibleRes] = await Promise.all([
          axios.get(this.baseUrl + '/models', {
            headers: { 'Authorization': 'Bearer ' + this.apiKey }
          }),
          axios.get(this.baseUrl + '/models/accessible', {
            headers: { 'Authorization': 'Bearer ' + this.apiKey }
          })
        ])

        const allModels = modelsRes.data.data || []
        const accessible = accessibleRes.data || {}
        this.allowedModelTypes = accessible.allowedModelTypes || []
        this.planName = accessible.planName || ''

        // 构建 modelVersion -> modelType 的映射（用于标记受限模型）
        const versionTypeMap = {}
        // 从模型列表推断类型
        for (const m of allModels) {
          const id = m.id.toLowerCase()
          if (id.includes('deepseek')) versionTypeMap[id] = 'deepseek'
          else if (id.includes('gpt') || id.includes('openai')) versionTypeMap[id] = 'openai'
          else if (id.includes('qwen') || id.includes('tongyi')) versionTypeMap[id] = 'qwen'
          else if (id.includes('glm') || id.includes('zhipu')) versionTypeMap[id] = 'zhipu'
          else if (id.includes('mimo')) versionTypeMap[id] = 'mimo'
        }

        // 标记受限模型
        const allowedSet = new Set(this.allowedModelTypes)
        this.models = allModels.map(m => {
          const type = versionTypeMap[m.id.toLowerCase()]
          return {
            ...m,
            _restricted: type ? !allowedSet.has(type) : false,
            _modelType: type
          }
        })

        // 自动选择第一个可用模型
        if (!this.selectedModel) {
          const firstAllowed = this.models.find(m => !m._restricted)
          if (firstAllowed) {
            this.selectedModel = firstAllowed.id
          }
        }
      } catch (e) {
        this.$message.error('加载模型列表失败')
      } finally {
        this.loadingModels = false
      }
    },
    onModelChange(val) {
      const model = this.models.find(m => m.id === val)
      if (model && model._restricted) {
        this.$message.warning('当前套餐不支持该模型，请先升级套餐')
        this.selectedModel = ''
      }
    },
    async sendRequest() {
      if (!this.apiKey || !this.selectedModel || !this.userMessage) {
        this.$message.warning('请填写必要信息')
        return
      }

      // 检查模型是否受限
      const model = this.models.find(m => m.id === this.selectedModel)
      if (model && model._restricted) {
        this.$message.warning('当前套餐不支持该模型，请升级套餐后重试')
        return
      }

      this.sending = true
      this.responseContent = ''
      this.usage = null
      this.streaming = true

      const messages = []
      if (this.systemPrompt) {
        messages.push({ role: 'system', content: this.systemPrompt })
      }
      messages.push({ role: 'user', content: this.userMessage })

      const requestBody = {
        model: this.selectedModel,
        messages: messages,
        stream: this.streamMode,
        temperature: this.temperature,
        max_tokens: this.maxTokens
      }

      this.requestDetail = JSON.stringify({
        url: this.baseUrl + '/chat/completions',
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': 'Bearer sk-...'
        },
        body: requestBody
      }, null, 2)

      if (this.streamMode) {
        await this.sendStreamRequest(requestBody)
      } else {
        await this.sendSyncRequest(requestBody)
      }

      this.sending = false
      this.streaming = false
    },
    async sendStreamRequest(body) {
      this.abortController = new AbortController()

      try {
        const response = await fetch(this.baseUrl + '/chat/completions', {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer ' + this.apiKey
          },
          body: JSON.stringify(body),
          signal: this.abortController.signal
        })

        if (!response.ok) {
          const errText = await response.text()
          this.$message.error('请求失败: HTTP ' + response.status)
          this.responseContent = errText
          return
        }

        const reader = response.body.getReader()
        const decoder = new TextDecoder()
        let buffer = ''

        while (true) {
          const { done, value } = await reader.read()
          if (done) break

          buffer += decoder.decode(value, { stream: true })
          const lines = buffer.split('\n')
          buffer = lines.pop() || ''

          for (const line of lines) {
            const trimmed = line.trim()
            if (!trimmed) continue

            // 兼容 "data: {...}" 和 "data:{...}" 两种格式
            let data = null
            if (trimmed.startsWith('data: ')) {
              data = trimmed.substring(6).trim()
            } else if (trimmed.startsWith('data:')) {
              data = trimmed.substring(5).trim()
            }

            if (data === null) continue

            if (data === '[DONE]') {
              this.streaming = false
              return
            }

            try {
              const chunk = JSON.parse(data)
              if (chunk.choices && chunk.choices[0]) {
                const delta = chunk.choices[0].delta
                if (delta && delta.content) {
                  this.responseContent += delta.content
                  this.scrollToBottom()
                }
                if (chunk.choices[0].finish_reason === 'stop') {
                  this.streaming = false
                }
              }
              if (chunk.usage) {
                this.usage = chunk.usage
              }
            } catch (e) {
              // 忽略解析错误
            }
          }
        }
      } catch (e) {
        if (e.name !== 'AbortError') {
          this.$message.error('请求失败: ' + e.message)
        }
      }
      this.streaming = false
    },
    async sendSyncRequest(body) {
      try {
        const response = await fetch(this.baseUrl + '/chat/completions', {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer ' + this.apiKey
          },
          body: JSON.stringify(body)
        })

        if (!response.ok) {
          const errText = await response.text()
          this.$message.error('请求失败: HTTP ' + response.status)
          this.responseContent = errText
          return
        }

        const data = await response.json()
        this.responseDetail = JSON.stringify(data, null, 2)

        if (data.choices && data.choices[0]) {
          this.responseContent = data.choices[0].message.content
        }
        if (data.usage) {
          this.usage = data.usage
        }
      } catch (e) {
        this.$message.error('请求失败: ' + e.message)
      }
    },
    stopStream() {
      if (this.abortController) {
        this.abortController.abort()
        this.abortController = null
      }
      this.streaming = false
    },
    clearResponse() {
      this.responseContent = ''
      this.usage = null
      this.requestDetail = null
      this.responseDetail = null
    },
    scrollToBottom() {
      this.$nextTick(() => {
        const el = this.$refs.responseContent
        if (el) {
          el.scrollTop = el.scrollHeight
        }
      })
    }
  }
}
</script>

<style scoped>
.api-test-container {
  padding: 24px;
  min-height: calc(100vh - 120px);
}

.page-header {
  margin-bottom: 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.page-header h2 {
  margin: 0 0 8px;
  font-size: 24px;
  color: #1e293b;
}

.page-header p {
  margin: 0;
  color: #64748b;
  font-size: 14px;
}

.plan-badge {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  background: linear-gradient(135deg, rgba(99,102,241,0.08), rgba(139,92,246,0.08));
  border: 1px solid rgba(99,102,241,0.2);
  border-radius: 8px;
  font-size: 13px;
  color: #6366f1;
  font-weight: 600;
}

.test-layout {
  display: flex;
  gap: 24px;
  height: calc(100vh - 200px);
}

.config-panel {
  width: 380px;
  flex-shrink: 0;
  overflow-y: auto;
}

.response-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
}

.panel-card {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
  margin-bottom: 16px;
}

.panel-card h3 {
  margin: 0 0 12px;
  font-size: 14px;
  color: #1e293b;
  font-weight: 600;
}

.key-info {
  margin-top: 8px;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #64748b;
}

.load-models {
  margin-top: 8px;
  text-align: center;
}

.model-access-info {
  margin-top: 10px;
  padding: 8px 12px;
  background: #f8fafc;
  border-radius: 8px;
  font-size: 12px;
}

.access-label {
  color: #64748b;
  margin-right: 4px;
}

.param-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.param-row span {
  font-size: 13px;
  color: #475569;
}

.send-btn {
  width: 100%;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  border: none;
  height: 44px;
  font-size: 15px;
}

.send-btn:hover {
  opacity: 0.9;
}

.response-card {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.response-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.response-header h3 {
  margin: 0;
}

.response-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.streaming-indicator {
  color: #6366f1;
  font-size: 13px;
  animation: pulse 1.5s infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

.usage-info {
  font-size: 12px;
  color: #94a3b8;
  font-family: 'JetBrains Mono', monospace;
}

.response-content {
  flex: 1;
  background: #1e1e1e;
  border-radius: 8px;
  padding: 20px;
  overflow-y: auto;
  min-height: 300px;
}

.response-content pre {
  margin: 0;
  color: #d4d4d4;
  font-family: 'Consolas', 'Monaco', monospace;
  font-size: 14px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
}

.loading-state {
  text-align: center;
  padding: 60px 0;
  color: #64748b;
}

.loading-state i {
  margin-right: 8px;
}

.empty-state {
  text-align: center;
  padding: 60px 0;
  color: #64748b;
}

.empty-state i {
  font-size: 48px;
  color: #94a3b8;
  margin-bottom: 16px;
  display: block;
}

.empty-state p {
  margin: 0;
}

.detail-card {
  max-height: 300px;
  overflow-y: auto;
}

.detail-card pre {
  margin: 0;
  font-size: 12px;
  color: #475569;
  font-family: 'Consolas', 'Monaco', monospace;
  white-space: pre-wrap;
  word-break: break-all;
}
</style>
