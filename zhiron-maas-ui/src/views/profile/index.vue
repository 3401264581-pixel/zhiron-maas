<template>
  <div class="profile-container">
    <el-row :gutter="24">
      <!-- 左侧：用户信息卡片 -->
      <el-col :span="8">
        <div class="profile-card">
          <div class="avatar-section">
            <div class="avatar">
              <span>{{ user.nickName ? user.nickName.charAt(0).toUpperCase() : 'U' }}</span>
            </div>
            <h3>{{ user.nickName || user.username }}</h3>
            <p class="username">@{{ user.username }}</p>
          </div>
          <div class="info-section">
            <div class="info-item">
              <i class="el-icon-message"></i>
              <span>{{ user.email || '未设置邮箱' }}</span>
            </div>
            <div class="info-item">
              <i class="el-icon-phone"></i>
              <span>{{ user.phone || '未设置手机号' }}</span>
            </div>
            <div class="info-item">
              <i class="el-icon-s-custom"></i>
              <span>{{ user.roles ? user.roles.join(', ') : '普通用户' }}</span>
            </div>
          </div>
          <div class="plan-section">
            <div class="plan-badge" :class="planBadgeClass">{{ planName }}</div>
            <p class="plan-desc">当前套餐</p>
            <div v-if="currentPlan" class="plan-detail">
              <div class="plan-stat">
                <span class="stat-label">已用配额</span>
                <span class="stat-value">{{ currentPlan.usedQuota || 0 }} / {{ currentPlan.totalQuota || 0 }}</span>
              </div>
              <el-progress
                :percentage="quotaPercent"
                :color="quotaPercent > 80 ? '#f56c6c' : '#6366f1'"
                :show-text="false"
                :stroke-width="6"
                style="margin: 6px 0 8px"
              />
              <div class="plan-stat">
                <span class="stat-label">到期时间</span>
                <span class="stat-value" :class="{ 'expiring': currentPlan.expiringSoon || currentPlan.expired }">
                  {{ formatExpireTime(currentPlan.expireTime) }}
                </span>
              </div>
              <div v-if="currentPlan.expired" class="plan-expired-warning">
                <i class="el-icon-warning"></i> 套餐已过期，请续费
              </div>
              <div v-else-if="currentPlan.expiringSoon" class="plan-expiring-warning">
                <i class="el-icon-time"></i> 套餐即将到期
              </div>
            </div>
            <el-button size="mini" class="plan-upgrade-btn" @click="$router.push('/ai/plan')">套餐中心</el-button>
          </div>
        </div>
      </el-col>

      <!-- 右侧：编辑表单 -->
      <el-col :span="16">
        <div class="form-card">
          <el-tabs v-model="activeTab">
            <!-- 基本信息 -->
            <el-tab-pane label="基本信息" name="info">
              <el-form ref="infoForm" :model="infoForm" :rules="infoRules" label-width="80px" class="profile-form">
                <el-form-item label="用户名">
                  <el-input v-model="user.username" disabled />
                </el-form-item>
                <el-form-item label="昵称" prop="nickName">
                  <el-input v-model="infoForm.nickName" placeholder="请输入昵称" />
                </el-form-item>
                <el-form-item label="邮箱" prop="email">
                  <el-input v-model="infoForm.email" placeholder="请输入邮箱" />
                </el-form-item>
                <el-form-item label="手机号" prop="phone">
                  <el-input v-model="infoForm.phone" placeholder="请输入手机号" />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" :loading="infoLoading" @click="handleUpdateInfo">保存修改</el-button>
                </el-form-item>
              </el-form>
            </el-tab-pane>

            <!-- 修改密码 -->
            <el-tab-pane label="修改密码" name="password">
              <el-form ref="passwordForm" :model="passwordForm" :rules="passwordRules" label-width="100px" class="profile-form">
                <el-form-item label="原密码" prop="oldPassword">
                  <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
                </el-form-item>
                <el-form-item label="新密码" prop="newPassword">
                  <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="请输入新密码（6-64位）" />
                </el-form-item>
                <el-form-item label="确认新密码" prop="confirmPassword">
                  <el-input v-model="passwordForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" :loading="passwordLoading" @click="handleChangePassword">修改密码</el-button>
                </el-form-item>
              </el-form>
            </el-tab-pane>
          </el-tabs>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import { getProfile, updateProfile, changePassword } from '@/api/profile'
import { getCurrentPlan } from '@/api/chat'

export default {
  name: 'Profile',
  data() {
    const validateConfirmPassword = (rule, value, callback) => {
      if (value !== this.passwordForm.newPassword) {
        callback(new Error('两次密码不一致'))
      } else {
        callback()
      }
    }
    return {
      activeTab: 'info',
      user: {},
      planName: '免费版',
      currentPlan: null,
      infoForm: {
        nickName: '',
        email: '',
        phone: ''
      },
      infoRules: {
        nickName: [{ max: 32, message: '昵称最长32个字符', trigger: 'blur' }],
        email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }]
      },
      passwordForm: {
        oldPassword: '',
        newPassword: '',
        confirmPassword: ''
      },
      passwordRules: {
        oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
        newPassword: [
          { required: true, message: '请输入新密码', trigger: 'blur' },
          { min: 6, max: 64, message: '长度在 6 到 64 个字符', trigger: 'blur' }
        ],
        confirmPassword: [
          { required: true, message: '请确认新密码', trigger: 'blur' },
          { validator: validateConfirmPassword, trigger: 'blur' }
        ]
      },
      infoLoading: false,
      passwordLoading: false
    }
  },
  computed: {
    planBadgeClass() {
      if (!this.currentPlan) return ''
      return 'plan-' + (this.currentPlan.planCode || 'free')
    },
    quotaPercent() {
      if (!this.currentPlan || !this.currentPlan.totalQuota) return 0
      return Math.min(100, Math.round((this.currentPlan.usedQuota / this.currentPlan.totalQuota) * 100))
    }
  },
  created() {
    this.fetchProfile()
    this.fetchCurrentPlan()
  },
  methods: {
    async fetchProfile() {
      try {
        const res = await getProfile()
        this.user = res.data
        this.infoForm.nickName = res.data.nickName || ''
        this.infoForm.email = res.data.email || ''
        this.infoForm.phone = res.data.phone || ''
      } catch (e) {
        this.$message.error('获取个人信息失败')
      }
    },
    async fetchCurrentPlan() {
      try {
        const res = await getCurrentPlan()
        this.currentPlan = res.data
        if (this.currentPlan) {
          this.planName = this.currentPlan.planName || '免费版'
        }
      } catch (e) {
        // ignore
      }
    },
    formatExpireTime(time) {
      if (!time) return '永久'
      return time.replace('T', ' ').substring(0, 10)
    },
    handleUpdateInfo() {
      this.$refs.infoForm.validate(async valid => {
        if (!valid) return
        this.infoLoading = true
        try {
          await updateProfile(this.infoForm)
          this.$message.success('保存成功')
          this.fetchProfile()
        } catch (e) {
          this.$message.error(e.message || '保存失败')
        } finally {
          this.infoLoading = false
        }
      })
    },
    handleChangePassword() {
      this.$refs.passwordForm.validate(async valid => {
        if (!valid) return
        this.passwordLoading = true
        try {
          await changePassword(this.passwordForm)
          this.$message.success('密码修改成功')
          this.passwordForm = { oldPassword: '', newPassword: '', confirmPassword: '' }
        } catch (e) {
          this.$message.error(e.message || '修改失败')
        } finally {
          this.passwordLoading = false
        }
      })
    }
  }
}
</script>

<style scoped>
.profile-container {
  padding: 24px;
}

.profile-card {
  background: #fff;
  border-radius: 16px;
  padding: 32px 24px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}

.avatar-section {
  text-align: center;
  margin-bottom: 24px;
}

.avatar {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 16px;
  font-size: 32px;
  color: #fff;
  font-weight: 700;
}

.avatar-section h3 {
  margin: 0 0 4px;
  font-size: 20px;
  color: #1e293b;
}

.avatar-section .username {
  margin: 0;
  font-size: 14px;
  color: #94a3b8;
}

.info-section {
  border-top: 1px solid #f1f5f9;
  padding-top: 20px;
  margin-bottom: 20px;
}

.info-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 0;
  color: #475569;
  font-size: 14px;
}

.info-item i {
  color: #94a3b8;
  font-size: 16px;
}

.plan-section {
  text-align: center;
  border-top: 1px solid #f1f5f9;
  padding-top: 20px;
}

.plan-badge {
  display: inline-block;
  padding: 6px 20px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  color: #fff;
  border-radius: 20px;
  font-size: 14px;
  font-weight: 600;
}

.plan-badge.plan-free {
  background: linear-gradient(135deg, #94a3b8, #64748b);
}

.plan-badge.plan-pro {
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
}

.plan-badge.plan-enterprise {
  background: linear-gradient(135deg, #f59e0b, #d97706);
}

.plan-desc {
  margin: 8px 0 0;
  font-size: 12px;
  color: #94a3b8;
}

.plan-detail {
  margin-top: 16px;
  text-align: left;
  padding: 0 8px;
}

.plan-stat {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  margin-bottom: 2px;
}

.stat-label {
  color: #94a3b8;
}

.stat-value {
  color: #475569;
  font-weight: 500;
  font-family: 'JetBrains Mono', monospace;
}

.stat-value.expiring {
  color: #f56c6c;
}

.plan-expired-warning,
.plan-expiring-warning {
  font-size: 12px;
  padding: 6px 10px;
  border-radius: 6px;
  margin-top: 8px;
}

.plan-expired-warning {
  background: #fef0f0;
  color: #f56c6c;
}

.plan-expiring-warning {
  background: #fdf6ec;
  color: #e6a23c;
}

.plan-upgrade-btn {
  margin-top: 12px;
  border-radius: 8px !important;
  border-color: #6366f1 !important;
  color: #6366f1 !important;
}

.form-card {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}

.profile-form {
  max-width: 500px;
  margin-top: 20px;
}

.profile-form >>> .el-input__inner {
  border-radius: 8px;
}

.profile-form >>> .el-button--primary {
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  border: none;
  border-radius: 8px;
}
</style>
