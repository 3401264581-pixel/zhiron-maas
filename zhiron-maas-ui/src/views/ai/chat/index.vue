<template>
  <div class="chat-container">
    <!-- 左侧：模型与参数 -->
    <div class="chat-sidebar">
      <div class="sidebar-section">
        <div class="sidebar-title">模型选择</div>
        <div class="model-cards">
          <div
            v-for="m in models"
            :key="m.value"
            class="model-card"
            :class="{ active: selectedModel === m.value }"
            @click="selectedModel = m.value"
          >
            <div class="model-icon" :style="{ background: m.gradient }">
              <i :class="m.icon" />
            </div>
            <div class="model-info">
              <div class="model-name">{{ m.label }}</div>
              <div class="model-desc">{{ m.desc }}</div>
            </div>
          </div>
        </div>
      </div>

      <div class="sidebar-divider" />

      <div class="sidebar-section">
        <el-button class="new-chat-btn" icon="el-icon-plus" @click="newChat">新对话</el-button>
      </div>

      <div class="sidebar-divider" />

      <div class="sidebar-section">
        <div class="sidebar-title">参数设置</div>
        <div class="param-item">
          <div class="param-label">系统提示</div>
          <el-input
            v-model="systemPrompt"
            type="textarea"
            :rows="3"
            placeholder="可选：设定AI角色"
          />
        </div>
        <div class="param-item">
          <div class="param-label">最大Token</div>
          <el-input-number v-model="maxTokens" :min="100" :max="32000" :step="100" size="small" />
        </div>
        <div class="param-item">
          <div class="param-label">温度 <span class="param-val">{{ temperature }}</span></div>
          <el-slider v-model="temperature" :min="0" :max="2" :step="0.1" />
        </div>
      </div>
    </div>

    <!-- 右侧：对话区域 -->
    <div class="chat-main">
      <div ref="messageList" class="message-list">
        <div v-if="messages.length === 0" class="empty-state">
          <div class="empty-icon">
            <svg viewBox="0 0 48 48" width="56" height="56">
              <defs>
                <linearGradient id="chatGrad" x1="0%" y1="0%" x2="100%" y2="100%">
                  <stop offset="0%" style="stop-color:#6366f1" />
                  <stop offset="100%" style="stop-color:#8b5cf6" />
                </linearGradient>
              </defs>
              <rect rx="12" width="48" height="48" fill="url(#chatGrad)" opacity="0.1" />
              <text x="24" y="32" text-anchor="middle" fill="url(#chatGrad)" font-size="22" font-weight="700">AI</text>
            </svg>
          </div>
          <div class="empty-title">开始对话</div>
          <div class="empty-sub">选择模型，输入你的问题</div>
        </div>

        <div
          v-for="(msg, index) in messages"
          :key="index"
          :class="['message-item', msg.role]"
        >
          <div class="message-avatar">
            <i :class="msg.role === 'user' ? 'el-icon-user' : 'el-icon-cpu'" />
          </div>
          <div class="message-bubble">
            <div class="message-text">{{ msg.content }}</div>
            <div v-if="msg.tokens" class="message-meta">
              <span class="meta-tag">Token: {{ msg.tokens }}</span>
              <span class="meta-tag">{{ msg.duration }}ms</span>
            </div>
          </div>
        </div>
      </div>

      <div class="input-area">
        <!-- 附件预览 -->
        <div v-if="attachments.length > 0" class="attachment-preview">
          <div v-for="(att, index) in attachments" :key="index" class="attachment-item">
            <img v-if="att.fileType && att.fileType.startsWith('image/')" :src="att.fileUrl" class="attachment-thumb" />
            <i v-else class="el-icon-document attachment-icon" />
            <span class="attachment-name">{{ att.fileName }}</span>
            <i class="el-icon-close attachment-remove" @click="removeAttachment(index)" />
          </div>
        </div>

        <div class="input-wrapper">
          <el-input
            v-model="inputText"
            type="textarea"
            :rows="3"
            placeholder="输入你的问题... (Ctrl+Enter 发送)"
            @keydown.ctrl.enter.native="sendMessage"
          />
          <div class="input-footer">
            <div class="input-actions">
              <el-upload
                action="/api/ai/chat/upload"
                :headers="uploadHeaders"
                :show-file-list="false"
                :before-upload="beforeUpload"
                :on-success="handleUploadSuccess"
                :on-error="handleUploadError"
                accept="image/png,image/jpeg,image/gif,image/webp"
              >
                <el-button class="upload-btn" icon="el-icon-picture-outline" circle size="small" />
              </el-upload>
              <span class="model-badge">
                <i class="el-icon-cpu" /> {{ currentModelLabel }}
              </span>
              <span v-if="estimatedCost" class="cost-estimate" title="预估费用">
                ≈¥{{ estimatedCost }}
              </span>
            </div>
            <el-button
              class="send-btn"
              icon="el-icon-s-promotion"
              :loading="sending"
              @click="sendMessage"
            >
              发送
            </el-button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { chat, getCurrentPlan } from '@/api/chat'

export default {
  name: 'AiChat',
  data() {
    return {
      allModels: [
        { value: 'deepseek', label: 'DeepSeek', desc: '高性价比推理', icon: 'el-icon-chat-dot-round', gradient: 'linear-gradient(135deg, #6366f1, #818cf8)' },
        { value: 'openai', label: 'OpenAI', desc: 'GPT系列模型', icon: 'el-icon-chat-dot-round', gradient: 'linear-gradient(135deg, #10b981, #34d399)' },
        { value: 'qwen', label: '通义千问', desc: '阿里云大模型', icon: 'el-icon-chat-dot-round', gradient: 'linear-gradient(135deg, #f59e0b, #fbbf24)' },
        { value: 'zhipu', label: '智谱AI', desc: 'GLM系列模型', icon: 'el-icon-chat-dot-round', gradient: 'linear-gradient(135deg, #06b6d4, #22d3ee)' },
        { value: 'mimo', label: '小米MiMo', desc: 'MiMo-v2.5-Pro', icon: 'el-icon-chat-dot-round', gradient: 'linear-gradient(135deg, #ff6b00, #ff9a56)' }
      ],
      models: [],
      selectedModel: 'deepseek',
      currentPlan: null,
      systemPrompt: '',
      maxTokens: 4096,
      temperature: 0.7,
      inputText: '',
      sending: false,
      streaming: false,
      useStream: true,
      messages: [],
      conversationId: null,
      attachments: [],
      eventSource: null,
      // 模型价格配置（每1K token，单位：元）
      modelPrices: {
        deepseek: { input: 0.001, output: 0.002 },
        openai: { input: 0.01, output: 0.03 },
        qwen: { input: 0.002, output: 0.006 },
        zhipu: { input: 0.005, output: 0.005 },
        mimo: { input: 0.001, output: 0.002 }
      }
    }
  },
  computed: {
    currentModelLabel() {
      const m = this.models.find(i => i.value === this.selectedModel)
      return m ? m.label : this.selectedModel
    },
    uploadHeaders() {
      return { 'Authorization': 'Bearer ' + localStorage.getItem('token') }
    },
    estimatedCost() {
      if (!this.inputText || this.inputText.trim().length === 0) return null
      const price = this.modelPrices[this.selectedModel]
      if (!price) return null
      // 估算token数：中文约1.5字/token，英文约4字符/token
      const inputLen = this.inputText.length
      const estimatedInputTokens = Math.ceil(inputLen / 2)
      const estimatedOutputTokens = Math.min(this.maxTokens, estimatedInputTokens * 2)
      const inputCost = (estimatedInputTokens / 1000) * price.input
      const outputCost = (estimatedOutputTokens / 1000) * price.output
      return (inputCost + outputCost).toFixed(4)
    }
  },
  created() {
    // 获取用户当前套餐，过滤可用模型
    this.loadUserPlan()
    // 从历史页面跳转过来时加载对话
    const cid = this.$route.query.conversationId
    if (cid) {
      this.loadConversation(Number(cid))
    }
    // 从模型广场跳转过来时选中模型
    const model = this.$route.query.model
    if (model) {
      this.selectedModel = model
    }
  },
  beforeDestroy() {
    this.closeSse()
  },
  methods: {
    async loadUserPlan() {
      try {
        const res = await getCurrentPlan()
        this.currentPlan = res.data
        // 根据套餐过滤可用模型
        if (this.currentPlan && this.currentPlan.modelAccess) {
          const allowedModels = this.currentPlan.modelAccess.split(',')
          this.models = this.allModels.filter(m => allowedModels.includes(m.value))
          // 如果当前选中的模型不在允许列表中，选择第一个可用模型
          if (!allowedModels.includes(this.selectedModel) && this.models.length > 0) {
            this.selectedModel = this.models[0].value
          }
        } else {
          // 如果没有套餐信息，显示所有模型
          this.models = [...this.allModels]
        }
      } catch (e) {
        // 获取套餐失败，显示所有模型
        this.models = [...this.allModels]
      }
    },
    newChat() {
      this.messages = []
      this.conversationId = null
      this.inputText = ''
      this.attachments = []
    },
    async loadConversation(cid) {
      try {
        const { getMessages } = await import('@/api/history')
        const res = await getMessages(cid)
        this.conversationId = cid
        this.messages = res.data.map(m => ({
          role: m.role,
          content: m.content,
          tokens: m.tokens || 0,
          duration: 0
        }))
        this.scrollToBottom()
      } catch (e) {
        this.$message.warning('加载对话失败')
      }
    },
    async sendMessage() {
      const text = this.inputText.trim()
      if (!text && this.attachments.length === 0) {
        this.$message.warning('请输入内容或上传图片')
        return
      }
      // 显示用户消息（包含附件提示）
      let displayText = text
      if (this.attachments.length > 0) {
        const imgCount = this.attachments.filter(a => a.fileType && a.fileType.startsWith('image/')).length
        if (imgCount > 0) displayText = (text ? text + '\n' : '') + '[附带' + imgCount + '张图片]'
      }
      this.messages.push({ role: 'user', content: displayText })
      const currentAttachments = [...this.attachments]
      this.inputText = ''
      this.attachments = []
      this.scrollToBottom()
      if (this.useStream) {
        this.sendStream(text, currentAttachments)
      } else {
        this.sendSync(text, currentAttachments)
      }
    },
    sendStream(text, atts) {
      this.sending = true
      this.streaming = true
      const aiMsg = { role: 'assistant', content: '', tokens: 0, duration: 0, loading: true }
      this.messages.push(aiMsg)
      const token = localStorage.getItem('token')
      const baseUrl = process.env.VUE_APP_BASE_API || '/api'
      const url = `${baseUrl}/ai/chat/stream`
      const reqBody = {
        modelType: this.selectedModel, prompt: text || '',
        systemPrompt: this.systemPrompt || undefined,
        maxTokens: this.maxTokens, temperature: this.temperature,
        conversationId: this.conversationId || undefined
      }
      if (atts && atts.length > 0) reqBody.attachments = atts
      fetch(url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + token },
        body: JSON.stringify(reqBody)
      }).then(response => {
        const reader = response.body.getReader()
        const decoder = new TextDecoder()
        let lineBuffer = ''
        const read = () => {
          reader.read().then(({ done, value }) => {
            if (done) {
              // 处理缓冲区中剩余的数据
              if (lineBuffer.trim()) this.processSseLine(lineBuffer, aiMsg)
              this.sending = false; this.streaming = false; aiMsg.loading = false; this.scrollToBottom(); return
            }
            lineBuffer += decoder.decode(value, { stream: true })
            const parts = lineBuffer.split('\n')
            lineBuffer = parts.pop() // 最后一个可能不完整，留到下次处理
            for (const part of parts) {
              if (part.trim()) this.processSseLine(part, aiMsg)
            }
            read()
          }).catch(() => { this.sending = false; this.streaming = false; aiMsg.loading = false; aiMsg.content = '连接中断，请重试' })
        }
        read()
      }).catch(err => { this.sending = false; this.streaming = false; aiMsg.loading = false; aiMsg.content = '请求异常：' + (err.message || '网络错误') })
    },
    async sendSync(text, atts) {
      this.sending = true
      try {
        const reqBody = {
          modelType: this.selectedModel, prompt: text || '',
          systemPrompt: this.systemPrompt || undefined,
          maxTokens: this.maxTokens, temperature: this.temperature,
          conversationId: this.conversationId || undefined
        }
        if (atts && atts.length > 0) reqBody.attachments = atts
        const res = await chat(reqBody)
        const data = res.data
        if (data.success) {
          if (data.conversationId) this.conversationId = data.conversationId
          this.messages.push({ role: 'assistant', content: data.content, tokens: data.totalTokens, duration: data.durationMs })
        } else {
          this.messages.push({ role: 'assistant', content: '调用失败：' + (data.errorMsg || '未知错误') })
        }
      } catch (e) {
        this.messages.push({ role: 'assistant', content: '请求异常：' + (e.message || '网络错误') })
      } finally { this.sending = false; this.scrollToBottom() }
    },
    closeSse() { if (this.eventSource) { this.eventSource.close(); this.eventSource = null } },
    beforeUpload(file) {
      const isImage = ['image/png', 'image/jpeg', 'image/gif', 'image/webp'].includes(file.type)
      if (!isImage) {
        this.$message.error('只能上传图片文件')
        return false
      }
      if (file.size > 10 * 1024 * 1024) {
        this.$message.error('文件大小不能超过10MB')
        return false
      }
      return true
    },
    handleUploadSuccess(response) {
      if (response.code === 200) {
        this.attachments.push(response.data)
        this.$message.success('上传成功')
      } else {
        this.$message.error(response.msg || '上传失败')
      }
    },
    handleUploadError() {
      this.$message.error('上传失败，请重试')
    },
    removeAttachment(index) {
      this.attachments.splice(index, 1)
    },
    processSseLine(line, aiMsg) {
      if (!line.startsWith('data:')) return
      try {
        const data = JSON.parse(line.substring(5).trim())
        if (data.type === 'chunk') { aiMsg.content += data.content; this.scrollToBottom() }
        else if (data.type === 'done') { aiMsg.tokens = data.totalTokens; aiMsg.duration = data.durationMs; aiMsg.loading = false; if (data.conversationId) this.conversationId = data.conversationId }
        else if (data.type === 'error') { aiMsg.content = '调用失败：' + (data.msg || '未知错误'); aiMsg.loading = false }
      } catch (e) { /* ignore partial JSON */ }
    },
    scrollToBottom() { this.$nextTick(() => { const el = this.$refs.messageList; if (el) el.scrollTop = el.scrollHeight }) }
  }
}
</script>

<style scoped>
.chat-container {
  display: flex;
  height: calc(100vh - 56px);
  background: #f0f2f5;
}

/* 侧边栏 */
.chat-sidebar {
  width: 300px;
  background: #ffffff;
  border-right: 1px solid #e2e8f0;
  overflow-y: auto;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
}

.sidebar-section {
  padding: 20px;
}

.sidebar-title {
  font-size: 12px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 1px;
  color: #94a3b8;
  margin-bottom: 14px;
}

.sidebar-divider {
  height: 1px;
  background: #e2e8f0;
  margin: 0 20px;
}

/* 模型卡片 */
.model-cards {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.model-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.model-card:hover {
  border-color: #c7d2fe;
  background: #f5f3ff;
}

.model-card.active {
  background: rgba(99, 102, 241, 0.06);
  border-color: #a5b4fc;
}

.model-icon {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  color: #fff;
  flex-shrink: 0;
}

.model-name {
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
}

.model-desc {
  font-size: 11px;
  color: #94a3b8;
  margin-top: 2px;
}

.param-item {
  margin-bottom: 18px;
}

.param-item:last-child {
  margin-bottom: 0;
}

.param-label {
  font-size: 13px;
  color: #475569;
  margin-bottom: 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.param-val {
  font-family: 'JetBrains Mono', monospace;
  color: #6366f1;
  font-size: 12px;
}

/* 主对话区 */
.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.message-list {
  flex: 1;
  overflow-y: auto;
  padding: 24px 32px;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding-top: 160px;
}

.empty-icon {
  margin-bottom: 16px;
}

.empty-title {
  font-size: 18px;
  font-weight: 600;
  color: #1e293b;
  margin-bottom: 6px;
}

.empty-sub {
  font-size: 13px;
  color: #94a3b8;
}

/* 消息气泡 */
.message-item {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
  animation: msgEnter 0.3s ease;
}

@keyframes msgEnter {
  from { opacity: 0; transform: translateY(8px); }
  to { opacity: 1; transform: translateY(0); }
}

.message-item.user {
  flex-direction: row-reverse;
}

.message-avatar {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  flex-shrink: 0;
}

.message-item.user .message-avatar {
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  color: #fff;
}

.message-item.assistant .message-avatar {
  background: #f1f5f9;
  border: 1px solid #e2e8f0;
  color: #6366f1;
}

.message-bubble {
  max-width: 70%;
  min-width: 0;
}

.message-text {
  padding: 12px 16px;
  border-radius: 16px;
  line-height: 1.7;
  word-break: break-word;
  font-size: 14px;
}

.message-item.user .message-text {
  background: linear-gradient(135deg, #6366f1, #7c3aed);
  color: #fff;
  border-bottom-right-radius: 4px;
}

.message-item.assistant .message-text {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  color: #1e293b;
  border-bottom-left-radius: 4px;
}

.message-meta {
  display: flex;
  gap: 8px;
  margin-top: 6px;
}

.meta-tag {
  font-size: 11px;
  padding: 2px 8px;
  background: rgba(99, 102, 241, 0.06);
  color: #6366f1;
  border-radius: 6px;
  font-family: 'JetBrains Mono', monospace;
}

/* 输入区域 */
.input-area {
  padding: 16px 32px 20px;
  border-top: 1px solid #e2e8f0;
  background: #ffffff;
}

.input-wrapper {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 14px;
  overflow: hidden;
  transition: border-color 0.3s ease;
}

.input-wrapper:focus-within {
  border-color: #a5b4fc;
  box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.08);
}

.input-wrapper >>> .el-textarea__inner {
  background: transparent !important;
  border: none !important;
  box-shadow: none !important;
  color: #1e293b !important;
  font-size: 14px;
  padding: 14px 16px 8px;
  resize: none;
}

.input-wrapper >>> .el-textarea__inner::placeholder {
  color: #94a3b8 !important;
}

.input-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 4px 12px 10px;
}

.model-badge {
  font-size: 12px;
  color: #6366f1;
  padding: 3px 10px;
  background: rgba(99, 102, 241, 0.06);
  border-radius: 8px;
  font-family: 'JetBrains Mono', monospace;
}

.model-badge i {
  margin-right: 4px;
  font-size: 11px;
}

.send-btn {
  border: none !important;
  border-radius: 10px !important;
  padding: 8px 20px !important;
  font-size: 13px !important;
  font-weight: 600 !important;
  color: #fff !important;
  background: linear-gradient(135deg, #6366f1, #8b5cf6) !important;
  box-shadow: 0 2px 8px rgba(99, 102, 241, 0.25) !important;
  transition: all 0.2s ease !important;
}

.send-btn:hover {
  box-shadow: 0 4px 16px rgba(99, 102, 241, 0.35) !important;
  transform: translateY(-1px);
}

.new-chat-btn {
  width: 100%;
  border: 1px dashed #c7d2fe !important;
  border-radius: 10px !important;
  color: #6366f1 !important;
  background: rgba(99, 102, 241, 0.04) !important;
  font-weight: 600 !important;
  transition: all 0.2s ease !important;
}

.new-chat-btn:hover {
  background: rgba(99, 102, 241, 0.08) !important;
  border-color: #a5b4fc !important;
}

/* 附件预览 */
.attachment-preview {
  display: flex;
  gap: 8px;
  padding: 8px 0;
  flex-wrap: wrap;
}

.attachment-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  font-size: 12px;
}

.attachment-thumb {
  width: 32px;
  height: 32px;
  object-fit: cover;
  border-radius: 4px;
}

.attachment-icon {
  font-size: 16px;
  color: #6366f1;
}

.attachment-name {
  max-width: 100px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #475569;
}

.attachment-remove {
  cursor: pointer;
  color: #94a3b8;
  font-size: 14px;
  transition: color 0.2s;
}

.attachment-remove:hover {
  color: #f56c6c;
}

/* 上传按钮和操作区 */
.input-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.upload-btn {
  border: 1px solid #e2e8f0 !important;
  background: #fff !important;
  color: #6366f1 !important;
  width: 28px !important;
  height: 28px !important;
  padding: 0 !important;
}

.upload-btn:hover {
  border-color: #a5b4fc !important;
  background: rgba(99, 102, 241, 0.04) !important;
}

.cost-estimate {
  font-size: 11px;
  color: #f59e0b;
  padding: 2px 8px;
  background: rgba(245, 158, 11, 0.08);
  border-radius: 6px;
  font-family: 'JetBrains Mono', monospace;
  font-weight: 500;
}

.message-list::-webkit-scrollbar,
.chat-sidebar::-webkit-scrollbar {
  width: 4px;
}

.message-list::-webkit-scrollbar-track,
.chat-sidebar::-webkit-scrollbar-track {
  background: transparent;
}

.message-list::-webkit-scrollbar-thumb,
.chat-sidebar::-webkit-scrollbar-thumb {
  background: rgba(0, 0, 0, 0.1);
  border-radius: 4px;
}
</style>
