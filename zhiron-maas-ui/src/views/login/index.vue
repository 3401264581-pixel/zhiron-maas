<template>
  <div class="login-container">
    <div class="login-card">
      <!-- Logo -->
      <div class="login-header">
        <div class="logo-mark">
          <svg viewBox="0 0 40 40" width="40" height="40">
            <defs>
              <linearGradient id="loginLogoGrad" x1="0%" y1="0%" x2="100%" y2="100%">
                <stop offset="0%" style="stop-color:#6366f1" />
                <stop offset="100%" style="stop-color:#8b5cf6" />
              </linearGradient>
            </defs>
            <rect rx="10" width="40" height="40" fill="url(#loginLogoGrad)" />
            <text x="20" y="27" text-anchor="middle" fill="#fff" font-size="20" font-weight="700" font-family="Inter, sans-serif">Z</text>
          </svg>
        </div>
        <h1 class="login-title">智融 MaaS</h1>
        <p class="login-subtitle">多模型聚合调度与 Token 统一管理中台</p>
      </div>

      <!-- 表单 -->
      <el-form ref="loginForm" :model="loginForm" :rules="loginRules" class="login-form" autocomplete="on" label-position="left">
        <el-form-item prop="username">
          <div class="input-label">用户名</div>
          <el-input
            ref="username"
            v-model="loginForm.username"
            placeholder="请输入用户名"
            name="username"
            type="text"
            tabindex="1"
            autocomplete="on"
            prefix-icon="el-icon-user"
          />
        </el-form-item>

        <el-form-item prop="password">
          <div class="input-label">密码</div>
          <el-input
            :key="passwordType"
            ref="password"
            v-model="loginForm.password"
            :type="passwordType"
            placeholder="请输入密码"
            name="password"
            tabindex="2"
            autocomplete="on"
            prefix-icon="el-icon-lock"
            @keyup.enter.native="handleLogin"
          />
          <span class="show-pwd" @click="showPwd">
            <i :class="passwordType === 'password' ? 'el-icon-view' : 'el-icon-hide'" />
          </span>
        </el-form-item>

        <el-button :loading="loading" class="login-btn" @click.native.prevent="handleLogin">
          {{ loading ? '登录中...' : '登 录' }}
        </el-button>
      </el-form>

      <div class="login-footer">
        <div class="register-link">
          还没有账号？<router-link to="/register">立即注册</router-link>
        </div>
        <span>默认账号: admin / 123456</span>
      </div>
    </div>
  </div>
</template>

<script>
import { login } from '@/api/auth'

export default {
  name: 'Login',
  data() {
    return {
      loginForm: {
        username: 'admin',
        password: '123456'
      },
      loginRules: {
        username: [{ required: true, trigger: 'blur', message: '请输入用户名' }],
        password: [{ required: true, trigger: 'blur', message: '请输入密码' }]
      },
      loading: false,
      passwordType: 'password',
      redirect: undefined
    }
  },
  watch: {
    $route: {
      handler: function(route) {
        this.redirect = route.query && route.query.redirect
      },
      immediate: true
    }
  },
  methods: {
    showPwd() {
      this.passwordType = this.passwordType === 'password' ? '' : 'password'
      this.$nextTick(() => this.$refs.password.focus())
    },
    handleLogin() {
      this.$refs.loginForm.validate(async valid => {
        if (!valid) return
        this.loading = true
        try {
          const res = await login(this.loginForm)
          const { token, userId, username, nickName, roles, planExpiringSoon, planExpireTime } = res.data
          localStorage.setItem('token', token)
          localStorage.setItem('userId', userId)
          localStorage.setItem('username', username)
          localStorage.setItem('nickName', nickName || username)
          localStorage.setItem('roles', JSON.stringify(roles || []))
          this.$message.success('登录成功')
          // 套餐到期提醒
          if (planExpiringSoon) {
            const expireDate = planExpireTime ? planExpireTime.replace('T', ' ').substring(0, 10) : ''
            this.$nextTick(() => {
              this.$notify({
                title: '套餐到期提醒',
                message: '您的付费套餐即将到期' + (expireDate ? '（' + expireDate + '）' : '') + '，请及时续费以避免服务降级。',
                type: 'warning',
                duration: 6000
              })
            })
          }
          this.$router.push({ path: this.redirect || '/' })
        } catch (e) {
          // 错误已在request拦截器中处理
        } finally {
          this.loading = false
        }
      })
    }
  }
}
</script>

<style scoped>
.login-container {
  min-height: 100vh;
  width: 100%;
  background: #f0f2f5;
  display: flex;
  justify-content: center;
  align-items: center;
  overflow: hidden;
  position: relative;
}

/* 登录卡片 */
.login-card {
  width: 420px;
  padding: 48px 40px 36px;
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 20px;
  box-shadow: 0 8px 40px rgba(0, 0, 0, 0.08);
  position: relative;
  z-index: 1;
  animation: cardEnter 0.6s ease;
}

@keyframes cardEnter {
  from {
    opacity: 0;
    transform: translateY(24px) scale(0.97);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

/* Header */
.login-header {
  text-align: center;
  margin-bottom: 36px;
}

.logo-mark {
  display: inline-flex;
  margin-bottom: 16px;
}

.login-title {
  font-size: 26px;
  font-weight: 700;
  color: #1e293b;
  margin: 0 0 8px;
  letter-spacing: 1px;
}

.login-subtitle {
  font-size: 13px;
  color: #94a3b8;
  margin: 0;
  letter-spacing: 0.5px;
}

/* 表单 */
.login-form {
  margin-bottom: 0;
}

.input-label {
  font-size: 13px;
  font-weight: 500;
  color: #475569;
  margin-bottom: 6px;
}

.login-form >>> .el-form-item {
  margin-bottom: 24px;
}

.login-form >>> .el-input__inner {
  height: 44px;
  line-height: 44px;
  background: #ffffff !important;
  border: 1px solid #e2e8f0 !important;
  border-radius: 10px !important;
  color: #1e293b !important;
  font-size: 14px;
  padding-left: 40px;
  transition: all 0.3s ease;
}

.login-form >>> .el-input__inner:focus {
  border-color: #6366f1 !important;
  box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.1) !important;
}

.login-form >>> .el-input__inner::placeholder {
  color: #94a3b8 !important;
}

.login-form >>> .el-input__prefix {
  left: 12px;
  color: #94a3b8;
}

.login-form >>> .el-input__prefix i {
  font-size: 16px;
  line-height: 44px;
}

.show-pwd {
  position: absolute;
  right: 12px;
  top: 0;
  font-size: 16px;
  color: #94a3b8;
  cursor: pointer;
  user-select: none;
  line-height: 44px;
}

.show-pwd:hover {
  color: #6366f1;
}

/* 登录按钮 */
.login-btn {
  width: 100%;
  height: 46px;
  margin-top: 8px;
  border: none !important;
  border-radius: 10px !important;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 2px;
  color: #fff !important;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%) !important;
  box-shadow: 0 4px 16px rgba(99, 102, 241, 0.25) !important;
  transition: all 0.3s ease !important;
}

.login-btn:hover {
  background: linear-gradient(135deg, #818cf8 0%, #a78bfa 100%) !important;
  box-shadow: 0 6px 24px rgba(99, 102, 241, 0.35) !important;
  transform: translateY(-1px);
}

.login-btn:active {
  transform: translateY(0);
}

/* 底部 */
.login-footer {
  text-align: center;
  margin-top: 24px;
  font-size: 12px;
  color: #94a3b8;
}

.register-link {
  margin-bottom: 12px;
  font-size: 14px;
  color: #64748b;
}

.register-link a {
  color: #6366f1;
  text-decoration: none;
  font-weight: 600;
}

.register-link a:hover {
  text-decoration: underline;
}

.login-footer span {
  padding: 4px 12px;
  background: #f8fafc;
  border-radius: 6px;
}
</style>
