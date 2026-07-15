<template>
  <div class="page-container">
    <!-- 搜索栏 -->
    <div class="glass-card search-bar">
      <el-input
        v-model="query.keyword"
        placeholder="搜索对话标题"
        prefix-icon="el-icon-search"
        clearable
        style="width: 240px"
        @keyup.enter.native="handleSearch"
      />
      <el-select v-model="query.modelType" placeholder="模型类型" clearable style="width: 160px; margin-left: 12px">
        <el-option label="DeepSeek" value="deepseek" />
        <el-option label="OpenAI" value="openai" />
        <el-option label="通义千问" value="qwen" />
        <el-option label="智谱AI" value="zhipu" />
        <el-option label="小米MiMo" value="mimo" />
      </el-select>
      <el-button type="primary" icon="el-icon-search" style="margin-left: 12px" @click="handleSearch">查询</el-button>
      <el-button icon="el-icon-refresh" @click="handleReset">重置</el-button>
    </div>

    <!-- 表格 -->
    <div class="glass-card" style="margin-top: 16px">
      <el-table :data="tableData" v-loading="loading" style="width: 100%">
        <el-table-column prop="title" label="对话标题" min-width="200" show-overflow-tooltip />
        <el-table-column prop="modelType" label="模型" width="120">
          <template slot-scope="{ row }">
            <el-tag :type="modelTagType(row.modelType)" size="small">{{ modelLabel(row.modelType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="messageCount" label="消息数" width="90" align="center" />
        <el-table-column prop="lastMessage" label="最后消息" min-width="200" show-overflow-tooltip />
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="150" align="center">
          <template slot-scope="{ row }">
            <el-button type="text" size="small" @click="handleView(row)">查看</el-button>
            <el-popconfirm title="确定删除该对话？" @confirm="handleDelete(row.id)">
              <el-button slot="reference" type="text" size="small" style="color: #f56c6c">删除</el-button>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-if="total > 0"
        :current-page.sync="query.pageNum"
        :page-size.sync="query.pageSize"
        :total="total"
        layout="total, sizes, prev, pager, next"
        :page-sizes="[10, 20, 50]"
        style="margin-top: 16px; text-align: right"
        @current-change="fetchData"
        @size-change="fetchData"
      />
    </div>

    <!-- 消息详情弹窗 -->
    <el-dialog :title="detailTitle" :visible.sync="detailVisible" width="700px" top="5vh">
      <div class="detail-messages" v-loading="detailLoading">
        <div v-for="msg in detailMessages" :key="msg.id" :class="['detail-msg', msg.role]">
          <div class="detail-avatar">
            <i :class="msg.role === 'user' ? 'el-icon-user' : 'el-icon-cpu'" />
          </div>
          <div class="detail-bubble">
            <div class="detail-text">{{ msg.content }}</div>
            <div v-if="msg.tokens" class="detail-meta">Token: {{ msg.tokens }}</div>
          </div>
        </div>
        <div v-if="!detailLoading && detailMessages.length === 0" style="text-align: center; color: #94a3b8; padding: 40px">
          暂无消息
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listConversations, getMessages, deleteConversation } from '@/api/history'

export default {
  name: 'AiHistory',
  data() {
    return {
      query: { pageNum: 1, pageSize: 10, keyword: '', modelType: '' },
      tableData: [],
      total: 0,
      loading: false,
      detailVisible: false,
      detailLoading: false,
      detailTitle: '',
      detailMessages: []
    }
  },
  created() {
    this.fetchData()
  },
  methods: {
    async fetchData() {
      this.loading = true
      try {
        const res = await listConversations(this.query)
        this.tableData = res.data.records
        this.total = res.data.total
      } catch (e) {
        // ignore
      } finally {
        this.loading = false
      }
    },
    handleSearch() {
      this.query.pageNum = 1
      this.fetchData()
    },
    handleReset() {
      this.query = { pageNum: 1, pageSize: 10, keyword: '', modelType: '' }
      this.fetchData()
    },
    async handleView(row) {
      this.detailTitle = row.title
      this.detailVisible = true
      this.detailLoading = true
      this.detailMessages = []
      try {
        const res = await getMessages(row.id)
        this.detailMessages = res.data
      } catch (e) {
        // ignore
      } finally {
        this.detailLoading = false
      }
    },
    async handleDelete(id) {
      try {
        await deleteConversation(id)
        this.$message.success('删除成功')
        this.fetchData()
      } catch (e) {
        // ignore
      }
    },
    modelLabel(type) {
      const map = { deepseek: 'DeepSeek', openai: 'OpenAI', qwen: '通义千问', zhipu: '智谱AI', mimo: 'MiMo' }
      return map[type] || type
    },
    modelTagType(type) {
      const map = { deepseek: '', openai: 'success', qwen: 'warning', zhipu: 'info', mimo: 'danger' }
      return map[type] || ''
    }
  }
}
</script>

<style scoped>
.page-container {
  padding: 20px;
}

.glass-card {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 16px;
  padding: 20px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
}

.search-bar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
}

.detail-messages {
  max-height: 60vh;
  overflow-y: auto;
  padding: 10px 0;
}

.detail-msg {
  display: flex;
  gap: 10px;
  margin-bottom: 16px;
}

.detail-msg.user {
  flex-direction: row-reverse;
}

.detail-avatar {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  flex-shrink: 0;
}

.detail-msg.user .detail-avatar {
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  color: #fff;
}

.detail-msg.assistant .detail-avatar {
  background: #f1f5f9;
  border: 1px solid #e2e8f0;
  color: #6366f1;
}

.detail-bubble {
  max-width: 80%;
}

.detail-text {
  padding: 10px 14px;
  border-radius: 12px;
  line-height: 1.7;
  word-break: break-word;
  font-size: 14px;
  white-space: pre-wrap;
}

.detail-msg.user .detail-text {
  background: linear-gradient(135deg, #6366f1, #7c3aed);
  color: #fff;
  border-bottom-right-radius: 4px;
}

.detail-msg.assistant .detail-text {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  color: #1e293b;
  border-bottom-left-radius: 4px;
}

.detail-meta {
  font-size: 11px;
  color: #94a3b8;
  margin-top: 4px;
  font-family: 'JetBrains Mono', monospace;
}

.detail-msg.user .detail-meta {
  text-align: right;
}
</style>
