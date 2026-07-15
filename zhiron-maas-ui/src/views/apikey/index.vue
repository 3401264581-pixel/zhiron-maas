<template>
  <div class="apikey-container">
    <div class="page-header">
      <div>
        <h2>API Key 管理</h2>
        <p>生成和管理您的API Key，用于调用AI模型接口</p>
      </div>
      <el-button type="primary" icon="el-icon-plus" @click="showGenerateDialog">生成新Key</el-button>
    </div>

    <!-- 使用说明 -->
    <div class="info-card">
      <h4><i class="el-icon-info"></i> 使用说明</h4>
      <p>API Key用于通过OpenAI兼容格式调用AI模型。在请求头中添加 <code>Authorization: Bearer sk-xxxx</code> 即可认证。</p>
      <p>Base URL: <code>{{ baseUrl }}</code></p>
    </div>

    <!-- Key列表 -->
    <div class="key-list">
      <el-table :data="keys" v-loading="loading" style="width: 100%">
        <el-table-column prop="name" label="名称" width="150" />
        <el-table-column label="API Key" min-width="280">
          <template slot-scope="{ row }">
            <div class="key-display">
              <code>{{ showKey[row.id] ? row.apiKey : maskKey(row.apiKey) }}</code>
              <el-button type="text" size="small" @click="toggleKey(row.id)">
                <i :class="showKey[row.id] ? 'el-icon-hide' : 'el-icon-view'"></i>
              </el-button>
              <el-button type="text" size="small" @click="copyKey(row.apiKey)">
                <i class="el-icon-document-copy"></i>
              </el-button>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="permissions" label="权限" width="100">
          <template slot-scope="{ row }">
            <el-tag :type="row.permissions === 'read_write' ? 'success' : 'info'" size="small">
              {{ row.permissions === 'read_write' ? '读写' : '只读' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="180" />
        <el-table-column prop="lastUsedAt" label="最后使用" width="180">
          <template slot-scope="{ row }">
            {{ row.lastUsedAt || '从未使用' }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template slot-scope="{ row }">
            <el-button type="text" size="small" @click="handleTest(row.apiKey)">测试</el-button>
            <el-popconfirm title="确定删除此Key？" @confirm="handleDelete(row.id)">
              <el-button slot="reference" type="text" size="small" class="delete-btn">删除</el-button>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="keys.length === 0 && !loading" class="empty-state">
        <i class="el-icon-key"></i>
        <p>暂无API Key</p>
        <el-button type="primary" size="small" @click="showGenerateDialog">生成第一个Key</el-button>
      </div>
    </div>

    <!-- 生成对话框 -->
    <el-dialog title="生成API Key" :visible.sync="dialogVisible" width="450px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="名称">
          <el-input v-model="form.name" placeholder="为Key取个名字（可选）" />
        </el-form-item>
        <el-form-item label="权限">
          <el-radio-group v-model="form.permissions">
            <el-radio label="read_write">读写</el-radio>
            <el-radio label="read">只读</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="generating" @click="handleGenerate">生成</el-button>
      </div>
    </el-dialog>

    <!-- 新Key显示对话框 -->
    <el-dialog title="API Key 已生成" :visible.sync="newKeyVisible" width="550px">
      <div class="new-key-display">
        <p class="warning"><i class="el-icon-warning"></i> 请立即复制保存，此Key只会显示一次！</p>
        <div class="key-box">
          <code>{{ newKey }}</code>
        </div>
      </div>
      <div slot="footer">
        <el-button type="primary" @click="copyKey(newKey)">复制Key</el-button>
        <el-button @click="newKeyVisible = false">关闭</el-button>
      </div>
    </el-dialog>

    <!-- 测试结果对话框 -->
    <el-dialog title="API Key 测试结果" :visible.sync="testResultVisible" width="450px">
      <div v-if="testResult" class="test-result">
        <div class="test-item">
          <span class="label">状态：</span>
          <el-tag :type="testResult.valid ? 'success' : 'danger'" size="small">
            {{ testResult.valid ? '有效' : '无效' }}
          </el-tag>
        </div>
        <div class="test-item">
          <span class="label">用户ID：</span>
          <span>{{ testResult.userId }}</span>
        </div>
        <div class="test-item">
          <span class="label">Key名称：</span>
          <span>{{ testResult.keyName }}</span>
        </div>
        <div class="test-item">
          <span class="label">权限：</span>
          <el-tag :type="testResult.permissions === 'read_write' ? 'success' : 'info'" size="small">
            {{ testResult.permissions === 'read_write' ? '读写' : '只读' }}
          </el-tag>
        </div>
        <div class="test-item">
          <span class="label">剩余配额：</span>
          <span class="quota">{{ testResult.remainingQuota?.toLocaleString() }} tokens</span>
        </div>
      </div>
      <div v-else-if="testLoading" class="test-loading">
        <i class="el-icon-loading"></i> 测试中...
      </div>
      <div slot="footer">
        <el-button type="primary" @click="testResultVisible = false">确定</el-button>
        <el-button @click="$router.push('/user/api-test')">去调试</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { generateKey, listKeys, deleteKey, testKey } from '@/api/apikey'

export default {
  name: 'ApiKey',
  data() {
    return {
      keys: [],
      loading: false,
      dialogVisible: false,
      newKeyVisible: false,
      testResultVisible: false,
      generating: false,
      testLoading: false,
      newKey: '',
      testResult: null,
      showKey: {},
      form: {
        name: '',
        permissions: 'read_write'
      },
      baseUrl: window.location.origin + '/api'
    }
  },
  created() {
    this.fetchKeys()
  },
  methods: {
    async fetchKeys() {
      this.loading = true
      try {
        const res = await listKeys()
        this.keys = res.data || []
      } catch (e) {
        this.$message.error('获取Key列表失败')
      } finally {
        this.loading = false
      }
    },
    showGenerateDialog() {
      this.form = { name: '', permissions: 'read_write' }
      this.dialogVisible = true
    },
    async handleGenerate() {
      this.generating = true
      try {
        const res = await generateKey(this.form)
        this.newKey = res.data.apiKey
        this.dialogVisible = false
        this.newKeyVisible = true
        this.fetchKeys()
      } catch (e) {
        this.$message.error('生成失败')
      } finally {
        this.generating = false
      }
    },
    async handleDelete(id) {
      try {
        await deleteKey(id)
        this.$message.success('删除成功')
        this.fetchKeys()
      } catch (e) {
        this.$message.error('删除失败')
      }
    },
    async handleTest(apiKey) {
      this.testLoading = true
      this.testResult = null
      this.testResultVisible = true
      try {
        const res = await testKey(apiKey)
        this.testResult = res.data
      } catch (e) {
        this.$message.error('测试失败')
        this.testResultVisible = false
      } finally {
        this.testLoading = false
      }
    },
    toggleKey(id) {
      this.$set(this.showKey, id, !this.showKey[id])
    },
    maskKey(key) {
      if (!key) return ''
      return key.substring(0, 10) + '...' + key.substring(key.length - 4)
    },
    copyKey(key) {
      navigator.clipboard.writeText(key).then(() => {
        this.$message.success('已复制到剪贴板')
      }).catch(() => {
        this.$message.error('复制失败，请手动复制')
      })
    }
  }
}
</script>

<style scoped>
.apikey-container {
  padding: 24px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 24px;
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

.page-header .el-button {
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  border: none;
}

.info-card {
  background: #f0f9ff;
  border: 1px solid #bae6fd;
  border-radius: 12px;
  padding: 16px 20px;
  margin-bottom: 24px;
}

.info-card h4 {
  margin: 0 0 8px;
  color: #0369a1;
  font-size: 14px;
}

.info-card p {
  margin: 4px 0;
  color: #475569;
  font-size: 13px;
}

.info-card code {
  background: #e0f2fe;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
  color: #0369a1;
}

.key-list {
  background: #fff;
  border-radius: 16px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}

.key-display {
  display: flex;
  align-items: center;
  gap: 4px;
}

.key-display code {
  font-family: 'JetBrains Mono', monospace;
  font-size: 13px;
  color: #475569;
}

.delete-btn {
  color: #ef4444 !important;
}

.empty-state {
  text-align: center;
  padding: 60px 0;
  color: #94a3b8;
}

.empty-state i {
  font-size: 48px;
  margin-bottom: 16px;
}

.empty-state p {
  margin: 0 0 16px;
}

.new-key-display .warning {
  color: #f59e0b;
  font-size: 14px;
  margin-bottom: 16px;
}

.new-key-display .warning i {
  margin-right: 4px;
}

.key-box {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 16px;
  text-align: center;
}

.key-box code {
  font-family: 'JetBrains Mono', monospace;
  font-size: 16px;
  color: #6366f1;
  word-break: break-all;
}

.test-result {
  padding: 16px 0;
}

.test-item {
  display: flex;
  align-items: center;
  padding: 12px 0;
  border-bottom: 1px solid #f0f0f0;
}

.test-item:last-child {
  border-bottom: none;
}

.test-item .label {
  width: 100px;
  color: #64748b;
  font-size: 14px;
}

.test-item .quota {
  color: #6366f1;
  font-weight: 600;
  font-family: 'JetBrains Mono', monospace;
}

.test-loading {
  text-align: center;
  padding: 40px 0;
  color: #64748b;
}

.test-loading i {
  margin-right: 8px;
}
</style>
