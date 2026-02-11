<!-- 页面：负责展示与交互逻辑。 -->
<template>
  <el-container style="min-height: 100vh">
    <el-aside width="230px" class="sidebar">
      <div class="logo">OpenVPN Admin</div>
      <el-menu router :default-active="$route.path" class="menu">
        <el-menu-item index="/dashboard">仪表盘</el-menu-item>
        <el-menu-item index="/users">用户管理</el-menu-item>
        <el-menu-item index="/create-user">新建用户</el-menu-item>
        <el-menu-item index="/download-records">下载记录</el-menu-item>
        <el-menu-item index="/audit">系统审计</el-menu-item>
        <el-menu-item index="/account">账号设置</el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="topbar">
        <div>
          <strong>{{ auth.username }}</strong>
          <span class="muted" style="margin-left: 10px">管理员</span>
        </div>
        <el-button type="danger" plain @click="onLogout">退出</el-button>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

// 当前登录用户状态。
const auth = useAuthStore()
// 初始化核心对象。
const router = useRouter()

// 退出登录并跳转到登录页。
const onLogout = async () => {
  await auth.logoutAll()
  await router.replace('/login')
}
</script>

<style scoped>
.sidebar {
  background: #1d1d1f;
  color: #f5f5f7;
  border-right: 1px solid rgba(255, 255, 255, 0.08);
}

.logo {
  padding: 20px;
  font-size: 18px;
  font-weight: 600;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.menu {
  border-right: none;
  background: transparent;
}

.menu :deep(.el-menu-item) {
  color: #e8e8ed;
}

.menu :deep(.el-menu-item.is-active) {
  background: #424245;
  color: #f5f5f7;
}

.topbar {
  background: #ffffff;
  border-bottom: 1px solid #e8e8ed;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.main {
  padding: 24px;
}
</style>
