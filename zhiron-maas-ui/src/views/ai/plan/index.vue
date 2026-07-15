<template>
  <div class="page-container">
    <!-- 当前套餐信息 -->
    <div v-if="currentPlan" class="current-plan-banner glass-card">
      <div class="banner-left">
        <div class="banner-label">当前套餐</div>
        <div class="banner-plan-name">{{ currentPlan.planName }}</div>
        <div class="banner-quota">
          已用 <strong>{{ currentPlan.usedQuota || 0 }}</strong> / {{ formatQuota(currentPlan.totalQuota) }} Token
        </div>
        <el-progress
          :percentage="quotaPercent"
          :color="quotaPercent > 80 ? '#f56c6c' : '#6366f1'"
          :stroke-width="8"
          style="max-width: 300px; margin-top: 8px"
        />
        <div v-if="currentPlan.modelAccess" class="banner-models">
          <span class="banner-models-label">可用模型：</span>
          <el-tag v-for="m in currentPlan.modelAccess.split(',')" :key="m" size="mini" type="success" style="margin: 2px">{{ formatModelName(m) }}</el-tag>
        </div>
      </div>
      <div class="banner-right">
        <div class="banner-expire" :class="{ 'expiring': currentPlan.expiringSoon || currentPlan.expired }">
          <i class="el-icon-time"></i>
          {{ currentPlan.expired ? '已过期' : (currentPlan.expiringSoon ? '即将到期' : '到期时间') }}：
          {{ formatExpireTime(currentPlan.expireTime) }}
        </div>
        <div v-if="currentPlan.expired" class="banner-warning">
          <i class="el-icon-warning"></i> 套餐已过期，请尽快续费或升级
        </div>
      </div>
    </div>

    <!-- 套餐选择卡片 -->
    <div class="section-header">
      <h3 class="section-title">选择套餐</h3>
      <p class="section-sub">升级套餐以获取更多Token配额和模型访问权限</p>
    </div>

    <div class="plan-cards stagger-children">
      <div
        v-for="plan in availablePlans"
        :key="plan.planId"
        class="plan-card glass-card card-enter"
        :class="{ 'current': currentPlan && currentPlan.planId === plan.planId, 'pro': plan.planCode === 'pro', 'enterprise': plan.planCode === 'enterprise' }"
      >
        <div v-if="currentPlan && currentPlan.planId === plan.planId" class="plan-current-tag">当前</div>
        <div class="plan-name">{{ plan.planName }}</div>
        <div class="plan-price">
          {{ plan.price > 0 ? '¥' + plan.price : '免费' }}
          <span v-if="plan.price > 0" class="plan-price-unit">/月</span>
        </div>
        <div class="plan-quota">{{ formatQuota(plan.totalQuota) }} Token</div>
        <div class="plan-features">
          <div class="feature-item">
            <i class="el-icon-check"></i>
            <span>{{ formatModels(plan.modelAccess) }}</span>
          </div>
          <div class="feature-item">
            <i class="el-icon-check"></i>
            <span>QPS限制：{{ plan.rateLimit }}</span>
          </div>
          <div v-if="plan.remark" class="feature-item">
            <i class="el-icon-check"></i>
            <span>{{ plan.remark }}</span>
          </div>
        </div>
        <el-button
          :type="getButtonType(plan)"
          class="subscribe-btn"
          :disabled="isCurrentOrFree(plan)"
          :loading="subscribingId === plan.planId"
          @click="handleSubscribe(plan)"
        >
          {{ getButtonText(plan) }}
        </el-button>
      </div>
    </div>

    <!-- 管理员：套餐管理表格 -->
    <template v-if="isAdmin">
      <div class="section-header" style="margin-top: 32px">
        <h3 class="section-title">套餐管理</h3>
        <el-button type="primary" icon="el-icon-plus" size="small" @click="handleAdd">新增套餐</el-button>
      </div>

      <div class="table-card glass-card">
        <el-table v-loading="loading" :data="planList" stripe>
          <el-table-column prop="planId" label="ID" width="60" align="center" />
          <el-table-column prop="planName" label="套餐名称" width="120" />
          <el-table-column prop="planCode" label="编码" width="100">
            <template slot-scope="scope">
              <el-tag size="small" type="info">{{ scope.row.planCode }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="totalQuota" label="Token配额" width="130">
            <template slot-scope="scope">{{ formatQuota(scope.row.totalQuota) }}</template>
          </el-table-column>
          <el-table-column prop="price" label="价格(元/月)" width="110" align="right" />
          <el-table-column prop="modelAccess" label="可访问模型" min-width="160" show-overflow-tooltip />
          <el-table-column prop="rateLimit" label="QPS限制" width="90" align="center" />
          <el-table-column prop="status" label="状态" width="90" align="center">
            <template slot-scope="scope">
              <el-switch v-model="scope.row.status" active-value="1" inactive-value="0" @change="handleStatusChange(scope.row)" />
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="创建时间" width="170" align="center" />
          <el-table-column label="操作" width="140" align="center" fixed="right">
            <template slot-scope="scope">
              <el-button type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)">编辑</el-button>
              <el-button type="text" icon="el-icon-delete" style="color:#f56c6c" @click="handleDelete(scope.row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <el-pagination class="pagination" :current-page="queryParams.pageNum" :page-sizes="[10, 20, 50]" :page-size="queryParams.pageSize" :total="total" layout="total, sizes, prev, pager, next, jumper" @size-change="handleSizeChange" @current-change="handleCurrentChange" />
      </div>
    </template>

    <!-- 新增/编辑弹窗 -->
    <el-dialog :title="form.planId ? '编辑套餐' : '新增套餐'" :visible.sync="dialogVisible" width="550px">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="套餐名称" prop="planName"><el-input v-model="form.planName" placeholder="请输入套餐名称" /></el-form-item>
        <el-form-item label="套餐编码" prop="planCode"><el-input v-model="form.planCode" placeholder="如 free/pro/enterprise" :disabled="!!form.planId" /></el-form-item>
        <el-form-item label="Token配额" prop="totalQuota"><el-input-number v-model="form.totalQuota" :min="1000" :step="100000" style="width:100%" /></el-form-item>
        <el-form-item label="价格(元/月)" prop="price"><el-input-number v-model="form.price" :min="0" :precision="2" :step="10" style="width:100%" /></el-form-item>
        <el-form-item label="可访问模型" prop="modelAccess">
          <el-checkbox-group v-model="modelAccessList">
            <el-checkbox label="deepseek">DeepSeek</el-checkbox>
            <el-checkbox label="openai">OpenAI</el-checkbox>
            <el-checkbox label="qwen">通义千问</el-checkbox>
            <el-checkbox label="zhipu">智谱</el-checkbox>
            <el-checkbox label="mimo">MiMo</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="QPS限制" prop="rateLimit"><el-input-number v-model="form.rateLimit" :min="1" :max="1000" style="width:100%" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" placeholder="可选" /></el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="dialogVisible = false">取 消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="submitForm">确 定</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listPlans, addPlan, updatePlan, deletePlan, changePlanStatus, getAvailablePlans, subscribePlan, getCurrentPlan } from '@/api/plan'

export default {
  name: 'AiPlan',
  data() {
    return {
      loading: false,
      submitLoading: false,
      planList: [],
      availablePlans: [],
      currentPlan: null,
      total: 0,
      subscribingId: null,
      queryParams: { pageNum: 1, pageSize: 10 },
      dialogVisible: false,
      modelAccessList: [],
      form: {},
      rules: {
        planName: [{ required: true, message: '请输入套餐名称', trigger: 'blur' }],
        planCode: [{ required: true, message: '请输入套餐编码', trigger: 'blur' }],
        totalQuota: [{ required: true, message: '请设置Token配额', trigger: 'blur' }],
        price: [{ required: true, message: '请设置价格', trigger: 'blur' }]
      }
    }
  },
  computed: {
    isAdmin() {
      const roles = JSON.parse(localStorage.getItem('roles') || '[]')
      return roles.includes('admin')
    },
    quotaPercent() {
      if (!this.currentPlan || !this.currentPlan.totalQuota) return 0
      return Math.min(100, Math.round((this.currentPlan.usedQuota / this.currentPlan.totalQuota) * 100))
    }
  },
  created() {
    this.fetchAvailablePlans()
    this.fetchCurrentPlan()
    if (this.isAdmin) {
      this.getList()
    }
  },
  methods: {
    async fetchAvailablePlans() {
      try {
        const res = await getAvailablePlans()
        this.availablePlans = res.data || []
      } catch (e) {
        // fallback to admin list
        try {
          const res = await listPlans({ pageNum: 1, pageSize: 100 })
          this.availablePlans = (res.data.records || []).filter(p => p.status === '1')
        } catch (e2) { /* ignore */ }
      }
    },
    async fetchCurrentPlan() {
      try {
        const res = await getCurrentPlan()
        this.currentPlan = res.data
      } catch (e) { /* ignore */ }
    },
    isCurrentOrFree(plan) {
      if (plan.planCode === 'free') return true
      return this.currentPlan && this.currentPlan.planId === plan.planId && !this.currentPlan.expired
    },
    getButtonType(plan) {
      if (this.isCurrentOrFree(plan)) return 'info'
      if (this.currentPlan && this.currentPlan.expired && this.currentPlan.planId === plan.planId) return 'warning'
      return 'primary'
    },
    getButtonText(plan) {
      if (plan.planCode === 'free') return '默认套餐'
      if (this.currentPlan && this.currentPlan.planId === plan.planId) {
        return this.currentPlan.expired ? '续费' : '当前套餐'
      }
      return '立即订购'
    },
    async handleSubscribe(plan) {
      try {
        const action = this.currentPlan && this.currentPlan.expired && this.currentPlan.planId === plan.planId ? '续费' : '订购'
        await this.$confirm(`确定${action}「${plan.planName}」？费用：¥${plan.price}/月`, '确认', { type: 'info' })
      } catch (e) { return }

      this.subscribingId = plan.planId
      try {
        const res = await subscribePlan(plan.planId)
        this.$message.success(res.data || '操作成功')
        this.fetchCurrentPlan()
        this.fetchAvailablePlans()
      } catch (e) {
        this.$message.error(e.message || '操作失败')
      } finally {
        this.subscribingId = null
      }
    },
    formatExpireTime(time) {
      if (!time) return '永久'
      return time.replace('T', ' ').substring(0, 10)
    },
    formatModels(modelAccess) {
      if (!modelAccess) return '所有模型'
      const names = { deepseek: 'DeepSeek', openai: 'OpenAI', qwen: '通义千问', zhipu: '智谱AI', mimo: 'MiMo' }
      return modelAccess.split(',').map(m => names[m] || m).join('、')
    },
    formatModelName(type) {
      const names = { deepseek: 'DeepSeek', openai: 'OpenAI', qwen: '通义千问', zhipu: '智谱AI', mimo: 'MiMo' }
      return names[type] || type
    },
    async getList() {
      this.loading = true
      try { const res = await listPlans(this.queryParams); this.planList = res.data.records; this.total = res.data.total } finally { this.loading = false }
    },
    resetForm() { this.form = { planId: null, planName: '', planCode: '', totalQuota: 100000, price: 0, modelAccess: '', rateLimit: 10, remark: '' }; this.modelAccessList = [] },
    handleAdd() { this.resetForm(); this.dialogVisible = true; this.$nextTick(() => { this.$refs.form && this.$refs.form.clearValidate() }) },
    handleUpdate(row) { this.form = { ...row }; this.modelAccessList = row.modelAccess ? row.modelAccess.split(',') : []; this.dialogVisible = true; this.$nextTick(() => { this.$refs.form && this.$refs.form.clearValidate() }) },
    submitForm() {
      this.$refs.form.validate(async valid => {
        if (!valid) return
        this.submitLoading = true
        try {
          this.form.modelAccess = this.modelAccessList.join(',')
          if (this.form.planId) { await updatePlan(this.form); this.$message.success('更新成功') }
          else { await addPlan(this.form); this.$message.success('新增成功') }
          this.dialogVisible = false; this.getList(); this.fetchAvailablePlans()
        } finally { this.submitLoading = false }
      })
    },
    handleDelete(row) { this.$confirm('确定删除套餐「' + row.planName + '」？', '提示', { type: 'warning' }).then(async () => { await deletePlan(row.planId); this.$message.success('删除成功'); this.getList() }).catch(() => {}) },
    async handleStatusChange(row) { try { await changePlanStatus(row.planId, row.status); this.$message.success('状态更新成功'); this.fetchAvailablePlans() } catch (e) { row.status = row.status === '1' ? '0' : '1' } },
    handleSizeChange(val) { this.queryParams.pageSize = val; this.getList() },
    handleCurrentChange(val) { this.queryParams.pageNum = val; this.getList() },
    formatQuota(val) { if (!val) return '0'; if (val >= 100000000) return (val / 100000000).toFixed(0) + '亿'; if (val >= 10000) return (val / 10000).toFixed(0) + '万'; return val.toString() }
  }
}
</script>

<style scoped>
.page-container { padding: 24px; }

.section-header {
  display: flex;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 16px;
}

.section-title {
  font-size: 16px;
  font-weight: 700;
  color: #1e293b;
  margin: 0;
}

.section-sub {
  font-size: 13px;
  color: #94a3b8;
  margin: 0;
}

/* 当前套餐横幅 */
.current-plan-banner {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 24px 28px;
  margin-bottom: 24px;
  background: linear-gradient(135deg, rgba(99,102,241,0.06), rgba(139,92,246,0.06));
  border: 1px solid rgba(99,102,241,0.15);
}

.banner-label {
  font-size: 12px;
  color: #6366f1;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 1px;
  margin-bottom: 4px;
}

.banner-plan-name {
  font-size: 22px;
  font-weight: 700;
  color: #1e293b;
  margin-bottom: 8px;
}

.banner-quota {
  font-size: 13px;
  color: #64748b;
}

.banner-quota strong {
  color: #6366f1;
  font-family: 'JetBrains Mono', monospace;
}

.banner-models {
  margin-top: 8px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
}

.banner-models-label {
  font-size: 12px;
  color: #64748b;
  margin-right: 4px;
}

.banner-right {
  text-align: right;
}

.banner-expire {
  font-size: 13px;
  color: #64748b;
}

.banner-expire.expiring {
  color: #f56c6c;
  font-weight: 600;
}

.banner-warning {
  font-size: 12px;
  color: #f56c6c;
  margin-top: 4px;
}

/* 套餐卡片 */
.plan-cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 20px;
  margin-bottom: 24px;
}

.plan-card {
  padding: 28px 24px;
  text-align: center;
  transition: all 0.3s ease;
  position: relative;
  overflow: hidden;
}

.plan-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 32px rgba(99, 102, 241, 0.12);
}

.plan-card.current {
  border-color: #6366f1;
  box-shadow: 0 0 0 2px rgba(99, 102, 241, 0.15);
}

.plan-card.pro {
  background: linear-gradient(180deg, rgba(99,102,241,0.03), rgba(139,92,246,0.03));
}

.plan-card.enterprise {
  background: linear-gradient(180deg, rgba(245,158,11,0.03), rgba(217,119,6,0.03));
}

.plan-current-tag {
  position: absolute;
  top: 12px;
  right: -28px;
  background: #6366f1;
  color: #fff;
  font-size: 11px;
  font-weight: 600;
  padding: 2px 32px;
  transform: rotate(45deg);
}

.plan-name {
  font-size: 20px;
  font-weight: 700;
  color: #1e293b;
  margin-bottom: 8px;
}

.plan-price {
  font-size: 36px;
  font-weight: 700;
  color: #6366f1;
  font-family: 'JetBrains Mono', monospace;
  margin: 16px 0 4px;
}

.plan-price-unit {
  font-size: 14px;
  font-weight: 400;
  color: #94a3b8;
}

.plan-quota {
  font-size: 13px;
  color: #64748b;
  margin-bottom: 20px;
}

.plan-features {
  text-align: left;
  padding: 16px;
  background: #f8fafc;
  border-radius: 10px;
  margin-bottom: 20px;
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #475569;
  padding: 6px 0;
}

.feature-item i {
  color: #10b981;
  font-size: 14px;
}

.subscribe-btn {
  width: 100%;
  border-radius: 10px !important;
  font-weight: 600 !important;
  height: 42px !important;
  font-size: 14px !important;
}

.subscribe-btn.el-button--primary {
  background: linear-gradient(135deg, #6366f1, #8b5cf6) !important;
  border: none !important;
  box-shadow: 0 4px 12px rgba(99, 102, 241, 0.25) !important;
}

.subscribe-btn.el-button--warning {
  background: linear-gradient(135deg, #f59e0b, #d97706) !important;
  border: none !important;
}

/* 管理员表格 */
.table-card { padding: 20px; }
.pagination { margin-top: 16px; text-align: right; }
</style>
