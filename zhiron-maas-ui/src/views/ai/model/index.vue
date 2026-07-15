<template>
  <div class="page-container">
    <!-- 搜索栏 -->
    <div class="filter-bar glass-card">
      <el-form :inline="true" :model="queryParams" class="filter-form">
        <el-form-item label="模型类型">
          <el-select v-model="queryParams.modelType" placeholder="全部" clearable size="small" style="width:140px">
            <el-option label="DeepSeek" value="deepseek" />
            <el-option label="OpenAI" value="openai" />
            <el-option label="通义千问" value="qwen" />
            <el-option label="智谱AI" value="zhipu" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="全部" clearable size="small" style="width:120px">
            <el-option label="正常" value="1" />
            <el-option label="停用" value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" size="small" @click="handleQuery">搜索</el-button>
          <el-button icon="el-icon-refresh" size="small" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 表格 -->
    <div class="table-card glass-card">
      <div class="table-toolbar">
        <el-button type="primary" icon="el-icon-plus" size="small" @click="handleAdd">新增模型</el-button>
      </div>

      <el-table v-loading="loading" :data="modelList" stripe>
        <el-table-column label="ID" prop="id" width="70" align="center" />
        <el-table-column label="模型名称" prop="modelName" min-width="120" show-overflow-tooltip />
        <el-table-column label="模型类型" prop="modelType" width="110" align="center">
          <template slot-scope="scope">
            <el-tag size="small" :type="modelTagType(scope.row.modelType)">{{ modelTypeLabel(scope.row.modelType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="模型版本" prop="modelVersion" width="130" align="center" />
        <el-table-column label="API地址" prop="apiUrl" min-width="200" show-overflow-tooltip />
        <el-table-column label="最大Token" prop="maxTokens" width="100" align="center" />
        <el-table-column label="温度" prop="temperature" width="80" align="center" />
        <el-table-column label="状态" width="90" align="center">
          <template slot-scope="scope">
            <el-switch v-model="scope.row.status" active-value="1" inactive-value="0" @change="handleStatusChange(scope.row)" />
          </template>
        </el-table-column>
        <el-table-column label="创建时间" prop="createTime" width="170" align="center" />
        <el-table-column label="操作" width="140" align="center" fixed="right">
          <template slot-scope="scope">
            <el-button type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)">编辑</el-button>
            <el-button type="text" icon="el-icon-delete" style="color:#f56c6c" @click="handleDelete(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        class="pagination"
        :current-page="queryParams.pageNum"
        :page-sizes="[10, 20, 50, 100]"
        :page-size="queryParams.pageSize"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
      />
    </div>

    <!-- 新增/编辑弹窗 -->
    <el-dialog :title="dialogTitle" :visible.sync="dialogVisible" width="520px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="模型名称" prop="modelName">
          <el-input v-model="form.modelName" placeholder="请输入模型名称" />
        </el-form-item>
        <el-form-item label="模型类型" prop="modelType">
          <el-select v-model="form.modelType" placeholder="请选择模型类型" :disabled="!!form.id">
            <el-option label="DeepSeek" value="deepseek" />
            <el-option label="OpenAI" value="openai" />
            <el-option label="通义千问" value="qwen" />
            <el-option label="智谱AI" value="zhipu" />
          </el-select>
        </el-form-item>
        <el-form-item label="API地址" prop="apiUrl">
          <el-input v-model="form.apiUrl" placeholder="请输入API地址" />
        </el-form-item>
        <el-form-item label="API密钥" prop="apiKey">
          <el-input v-model="form.apiKey" placeholder="请输入API密钥" show-password />
        </el-form-item>
        <el-form-item label="模型版本" prop="modelVersion">
          <el-input v-model="form.modelVersion" placeholder="如 deepseek-chat / gpt-4o" />
        </el-form-item>
        <el-form-item label="最大Token" prop="maxTokens">
          <el-input-number v-model="form.maxTokens" :min="1" :max="128000" />
        </el-form-item>
        <el-form-item label="温度" prop="temperature">
          <el-slider v-model="form.temperature" :min="0" :max="2" :step="0.1" show-input />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="dialogVisible = false">取 消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="submitForm">确 定</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listModel, addModel, updateModel, deleteModel, changeModelStatus } from '@/api/aiModel'

export default {
  name: 'AiModel',
  data() {
    return {
      loading: false, submitLoading: false, dialogVisible: false, dialogTitle: '',
      modelList: [], total: 0,
      queryParams: { pageNum: 1, pageSize: 10, modelType: undefined, status: undefined },
      form: { id: undefined, modelName: '', modelType: '', apiUrl: '', apiKey: '', modelVersion: '', maxTokens: 4096, temperature: 0.7, remark: '' },
      rules: {
        modelName: [{ required: true, message: '请输入模型名称', trigger: 'blur' }],
        modelType: [{ required: true, message: '请选择模型类型', trigger: 'change' }],
        apiUrl: [{ required: true, message: '请输入API地址', trigger: 'blur' }],
        apiKey: [{ required: true, message: '请输入API密钥', trigger: 'blur' }],
        modelVersion: [{ required: true, message: '请输入模型版本', trigger: 'blur' }]
      }
    }
  },
  created() { this.getList() },
  methods: {
    async getList() {
      this.loading = true
      try { const res = await listModel(this.queryParams); this.modelList = res.data.records; this.total = res.data.total } finally { this.loading = false }
    },
    handleQuery() { this.queryParams.pageNum = 1; this.getList() },
    resetQuery() { this.queryParams = { pageNum: 1, pageSize: 10, modelType: undefined, status: undefined }; this.getList() },
    handleSizeChange(val) { this.queryParams.pageSize = val; this.getList() },
    handleCurrentChange(val) { this.queryParams.pageNum = val; this.getList() },
    handleAdd() {
      this.dialogTitle = '新增模型配置'
      this.form = { id: undefined, modelName: '', modelType: '', apiUrl: '', apiKey: '', modelVersion: '', maxTokens: 4096, temperature: 0.7, remark: '' }
      this.dialogVisible = true
      this.$nextTick(() => this.$refs.form && this.$refs.form.clearValidate())
    },
    handleUpdate(row) {
      this.dialogTitle = '编辑模型配置'; this.form = { ...row }; this.dialogVisible = true
      this.$nextTick(() => this.$refs.form && this.$refs.form.clearValidate())
    },
    submitForm() {
      this.$refs.form.validate(async valid => {
        if (!valid) return
        this.submitLoading = true
        try {
          if (this.form.id) { await updateModel(this.form); this.$message.success('更新成功') }
          else { await addModel(this.form); this.$message.success('新增成功') }
          this.dialogVisible = false; this.getList()
        } finally { this.submitLoading = false }
      })
    },
    handleDelete(row) {
      this.$confirm('确认删除模型【' + row.modelName + '】？', '提示', { type: 'warning' })
        .then(async () => { await deleteModel(row.id); this.$message.success('删除成功'); this.getList() }).catch(() => {})
    },
    async handleStatusChange(row) {
      const text = row.status === '1' ? '启用' : '停用'
      try { await changeModelStatus(row.id, row.status); this.$message.success(text + '成功') }
      catch { row.status = row.status === '1' ? '0' : '1' }
    },
    modelTagType(type) { const map = { deepseek: '', openai: 'success', qwen: 'warning', zhipu: 'info' }; return map[type] || '' },
    modelTypeLabel(type) { const map = { deepseek: 'DeepSeek', openai: 'OpenAI', qwen: '通义千问', zhipu: '智谱AI' }; return map[type] || type }
  }
}
</script>

<style scoped>
.page-container { padding: 24px; }
.filter-bar { padding: 16px 20px; margin-bottom: 16px; }
.table-card { padding: 20px; }
.table-toolbar { margin-bottom: 16px; }
.pagination { margin-top: 16px; text-align: right; }
</style>
