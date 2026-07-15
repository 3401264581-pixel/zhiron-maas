<template>
  <div class="app-wrapper" :class="{ 'sidebar-collapsed': isCollapsed }">
    <!-- 左侧菜单 -->
    <div class="sidebar">
      <div class="sidebar-header">
        <div class="logo-icon">
          <svg viewBox="0 0 32 32" width="28" height="28">
            <defs>
              <linearGradient id="logoGrad" x1="0%" y1="0%" x2="100%" y2="100%">
                <stop offset="0%" style="stop-color:#6366f1" />
                <stop offset="100%" style="stop-color:#8b5cf6" />
              </linearGradient>
            </defs>
            <rect rx="8" width="32" height="32" fill="url(#logoGrad)" />
            <text x="16" y="22" text-anchor="middle" fill="#fff" font-size="16" font-weight="700" font-family="Inter, sans-serif">Z</text>
          </svg>
        </div>
        <span v-if="!isCollapsed" class="logo-text">智融 MaaS</span>
      </div>

      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapsed"
        :unique-opened="true"
        router
        class="sidebar-menu"
      >
        <el-menu-item index="/dashboard">
          <i class="el-icon-s-home" />
          <span slot="title">首页</span>
        </el-menu-item>

        <el-menu-item index="/docs">
          <i class="el-icon-document" />
          <span slot="title">开发文档</span>
        </el-menu-item>

        <el-submenu index="/user">
          <template slot="title">
            <i class="el-icon-user" />
            <span>用户中心</span>
          </template>
          <el-menu-item index="/user/profile">
            <i class="el-icon-user-solid" />
            <span slot="title">个人中心</span>
          </el-menu-item>
          <el-menu-item index="/user/apikeys">
            <i class="el-icon-key" />
            <span slot="title">API Key</span>
          </el-menu-item>
          <el-menu-item index="/user/wallet">
            <i class="el-icon-wallet" />
            <span slot="title">我的钱包</span>
          </el-menu-item>
          <el-menu-item index="/user/api-test">
            <i class="el-icon-s-promotion" />
            <span slot="title">API 调试</span>
          </el-menu-item>
        </el-submenu>

        <el-submenu index="/ai">
          <template slot="title">
            <i class="el-icon-cpu" />
            <span>AI服务</span>
          </template>
          <el-menu-item index="/ai/chat">
            <i class="el-icon-chat-dot-round" />
            <span slot="title">AI对话</span>
          </el-menu-item>
          <el-menu-item index="/ai/models">
            <i class="el-icon-s-grid" />
            <span slot="title">模型广场</span>
          </el-menu-item>
          <el-menu-item v-if="isAdmin" index="/ai/model">
            <i class="el-icon-setting" />
            <span slot="title">模型管理</span>
          </el-menu-item>
          <el-menu-item v-if="isAdmin" index="/ai/log">
            <i class="el-icon-document" />
            <span slot="title">调用日志</span>
          </el-menu-item>
          <el-menu-item index="/ai/plan">
            <i class="el-icon-s-goods" />
            <span slot="title">{{ isAdmin ? '套餐管理' : '套餐中心' }}</span>
          </el-menu-item>
          <el-menu-item index="/ai/usage">
            <i class="el-icon-s-data" />
            <span slot="title">用量统计</span>
          </el-menu-item>
          <el-menu-item index="/ai/history">
            <i class="el-icon-time" />
            <span slot="title">对话历史</span>
          </el-menu-item>
        </el-submenu>
      </el-menu>

      <div class="sidebar-footer">
        <div class="user-avatar">
          <span>{{ nickName.charAt(0) }}</span>
        </div>
        <div v-if="!isCollapsed" class="user-detail">
          <div class="user-name">{{ nickName }}</div>
          <div class="user-role">{{ roleName }}</div>
        </div>
      </div>
    </div>

    <!-- 右侧主区域 -->
    <div class="main-container">
      <div class="navbar">
        <div class="navbar-left">
          <i
            class="collapse-btn"
            :class="isCollapsed ? 'el-icon-s-unfold' : 'el-icon-s-fold'"
            @click="toggleSidebar"
          />
          <el-breadcrumb separator="/">
            <el-breadcrumb-item v-for="(item, index) in breadcrumbs" :key="index">
              {{ item }}
            </el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="navbar-right">
          <el-dropdown trigger="click" @command="handleCommand">
            <span class="user-info">
              <div class="nav-avatar">{{ nickName.charAt(0) }}</div>
              <span class="username">{{ nickName }}</span>
              <i class="el-icon-arrow-down" />
            </span>
            <el-dropdown-menu slot="dropdown">
              <el-dropdown-item command="logout">
                <i class="el-icon-switch-button" /> 退出登录
              </el-dropdown-item>
            </el-dropdown-menu>
          </el-dropdown>
        </div>
      </div>

      <div class="app-main">
        <router-view />
      </div>
    </div>
  </div>
</template>

<script>
import { logout } from '@/api/auth'

export default {
  name: 'Layout',
  data() {
    return {
      isCollapsed: false,
      nickName: localStorage.getItem('nickName') || '用户'
    }
  },
  computed: {
    activeMenu() {
      return this.$route.path
    },
    breadcrumbs() {
      const matched = this.$route.matched
      const crumbs = []
      matched.forEach(item => {
        if (item.meta && item.meta.title) {
          crumbs.push(item.meta.title)
        }
      })
      return crumbs
    },
    isAdmin() {
      const roles = JSON.parse(localStorage.getItem('roles') || '[]')
      return roles.includes('admin')
    },
    roleName() {
      const roles = JSON.parse(localStorage.getItem('roles') || '[]')
      if (roles.includes('admin')) return '管理员'
      if (roles.includes('user')) return '普通用户'
      return '用户'
    }
  },
  methods: {
    toggleSidebar() {
      this.isCollapsed = !this.isCollapsed
    },
    async handleCommand(command) {
      if (command === 'logout') {
        try {
          await logout()
        } catch (e) {
          // 忽略登出接口错误
        }
        localStorage.removeItem('token')
        localStorage.removeItem('userId')
        localStorage.removeItem('username')
        localStorage.removeItem('nickName')
        localStorage.removeItem('roles')
        this.$router.push('/login')
      }
    }
  }
}
</script>

<style scoped>
.app-wrapper {
  display: flex;
  height: 100vh;
  overflow: hidden;
}

/* ==================== 侧边栏 ==================== */
.sidebar {
  width: 220px;
  height: 100vh;
  background: #ffffff;
  border-right: 1px solid #e2e8f0;
  transition: width 0.3s ease;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.sidebar-collapsed .sidebar {
  width: 64px;
}

/* Logo */
.sidebar-header {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 0 16px;
  border-bottom: 1px solid #e2e8f0;
  flex-shrink: 0;
}

.logo-icon {
  flex-shrink: 0;
}

.logo-text {
  font-size: 17px;
  font-weight: 700;
  letter-spacing: 1px;
  color: #1e293b;
  white-space: nowrap;
}

/* 菜单 */
.sidebar-menu {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  border-right: none !important;
  padding: 8px 0;
  background: transparent !important;
}

.sidebar-menu >>> .el-menu {
  background: transparent !important;
  border-right: none !important;
}

.sidebar-menu >>> .el-menu-item,
.sidebar-menu >>> .el-submenu__title {
  height: 44px;
  line-height: 44px;
  margin: 2px 8px;
  border-radius: 8px;
  color: #475569 !important;
  font-size: 14px;
  transition: all 0.2s ease;
  background: transparent !important;
}

.sidebar-menu >>> .el-menu-item i,
.sidebar-menu >>> .el-submenu__title i {
  color: #94a3b8 !important;
  margin-right: 10px;
  font-size: 17px;
  transition: color 0.2s ease;
}

.sidebar-menu >>> .el-menu-item:hover,
.sidebar-menu >>> .el-submenu__title:hover {
  background: rgba(99, 102, 241, 0.06) !important;
  color: #1e293b !important;
}

.sidebar-menu >>> .el-menu-item:hover i,
.sidebar-menu >>> .el-submenu__title:hover i {
  color: #6366f1 !important;
}

.sidebar-menu >>> .el-menu-item.is-active {
  background: rgba(99, 102, 241, 0.08) !important;
  color: #4f46e5 !important;
  position: relative;
}

.sidebar-menu >>> .el-menu-item.is-active::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 3px;
  height: 20px;
  background: linear-gradient(180deg, #6366f1, #8b5cf6);
  border-radius: 0 3px 3px 0;
}

.sidebar-menu >>> .el-menu-item.is-active i {
  color: #6366f1 !important;
}

.sidebar-menu >>> .el-submenu .el-menu {
  background: transparent !important;
  padding: 0;
}

.sidebar-menu >>> .el-submenu .el-menu .el-menu-item {
  padding-left: 52px !important;
  height: 40px;
  line-height: 40px;
  font-size: 13px;
}

/* 底部用户 */
.sidebar-footer {
  padding: 16px;
  border-top: 1px solid #e2e8f0;
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.user-avatar {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  flex-shrink: 0;
}

.user-detail {
  overflow: hidden;
}

.user-name {
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.user-role {
  font-size: 11px;
  color: #94a3b8;
  margin-top: 1px;
}

/* ==================== 主容器 ==================== */
.main-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  min-width: 0;
}

/* ==================== 顶部栏 ==================== */
.navbar {
  height: 56px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  background: #ffffff;
  border-bottom: 1px solid #e2e8f0;
  flex-shrink: 0;
}

.navbar-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.collapse-btn {
  font-size: 20px;
  cursor: pointer;
  color: #94a3b8;
  transition: all 0.2s ease;
  padding: 4px;
  border-radius: 6px;
}

.collapse-btn:hover {
  color: #6366f1;
  background: rgba(99, 102, 241, 0.06);
}

.navbar-right {
  display: flex;
  align-items: center;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: #475569;
  font-size: 14px;
  padding: 4px 8px;
  border-radius: 8px;
  transition: all 0.2s ease;
}

.user-info:hover {
  color: #1e293b;
  background: rgba(0, 0, 0, 0.04);
}

.user-info i.el-icon-arrow-down {
  font-size: 12px;
  color: #94a3b8;
}

.nav-avatar {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 12px;
  font-weight: 600;
}

.username {
  margin: 0;
  font-weight: 500;
}

/* ==================== 主内容区 ==================== */
.app-main {
  flex: 1;
  overflow-y: auto;
  background: #f0f2f5;
  padding: 0;
}

/* 面包屑 */
.navbar >>> .el-breadcrumb__inner {
  color: #94a3b8 !important;
  font-weight: 400 !important;
  font-size: 13px;
}

.navbar >>> .el-breadcrumb__separator {
  color: #cbd5e1 !important;
}

.navbar >>> .el-breadcrumb__item:last-child .el-breadcrumb__inner {
  color: #475569 !important;
}

/* 下拉菜单 */
.navbar >>> .el-dropdown-menu {
  background: #ffffff !important;
  border: 1px solid #e2e8f0 !important;
  border-radius: 10px !important;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1) !important;
  padding: 4px !important;
}

.navbar >>> .el-dropdown-menu__item {
  color: #475569 !important;
  border-radius: 6px !important;
  padding: 8px 16px !important;
  font-size: 13px;
}

.navbar >>> .el-dropdown-menu__item:hover {
  background: rgba(99, 102, 241, 0.06) !important;
  color: #1e293b !important;
}

.navbar >>> .el-dropdown-menu__item i {
  margin-right: 8px;
  color: #94a3b8;
}
</style>
