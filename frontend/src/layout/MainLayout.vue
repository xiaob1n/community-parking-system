<template>
  <el-container class="layout-root">
    <el-aside width="220px" class="sidebar">
      <div class="brand">
        <el-icon size="22"><Van /></el-icon>
        <span>小区车位管理系统</span>
      </div>
      <el-menu
        :default-active="route.path"
        router
        background-color="#1e293b"
        text-color="#cbd5e1"
        active-text-color="#ffffff"
      >
        <template v-if="admin">
          <el-menu-item index="/admin/dashboard"><el-icon><DataAnalysis /></el-icon><span>数据概览</span></el-menu-item>
          <el-menu-item index="/admin/zones"><el-icon><OfficeBuilding /></el-icon><span>区域管理</span></el-menu-item>
          <el-menu-item index="/admin/spaces"><el-icon><Grid /></el-icon><span>车位管理</span></el-menu-item>
          <el-menu-item index="/admin/users"><el-icon><User /></el-icon><span>业主管理</span></el-menu-item>
          <el-menu-item index="/admin/vehicles"><el-icon><Van /></el-icon><span>车辆管理</span></el-menu-item>
          <el-menu-item index="/admin/applications"><el-icon><DocumentChecked /></el-icon><span>申请审批</span></el-menu-item>
          <el-menu-item index="/admin/logs"><el-icon><List /></el-icon><span>变更日志</span></el-menu-item>
        </template>
        <template v-else>
          <el-menu-item index="/owner/spaces"><el-icon><Grid /></el-icon><span>我的车位</span></el-menu-item>
          <el-menu-item index="/owner/vehicles"><el-icon><Van /></el-icon><span>我的车辆</span></el-menu-item>
          <el-menu-item index="/owner/available"><el-icon><Search /></el-icon><span>空闲车位</span></el-menu-item>
          <el-menu-item index="/owner/applications"><el-icon><Document /></el-icon><span>申请中心</span></el-menu-item>
        </template>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-title">{{ route.meta.title || '工作台' }}</div>
        <div class="header-right">
          <el-tag :type="admin ? 'danger' : 'success'" effect="plain">
            {{ admin ? '物业管理员' : '业主' }}
          </el-tag>
          <span class="user-name">{{ authState.user?.realName }}</span>
          <el-button link type="primary" @click="logout">退出登录</el-button>
        </div>
      </el-header>
      <el-main class="main-area">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authState, clearAuth, isAdmin } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const admin = computed(() => isAdmin())

function logout() {
  clearAuth()
  router.push('/login')
}
</script>

<style scoped>
.layout-root {
  height: 100vh;
}
.sidebar {
  background: #1e293b;
  color: #fff;
  display: flex;
  flex-direction: column;
}
.brand {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  border-bottom: 1px solid #334155;
}
.el-menu {
  border-right: none;
}
.header {
  background: #fff;
  border-bottom: 1px solid #e5e7eb;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
}
.header-title {
  font-size: 17px;
  font-weight: 600;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.user-name {
  font-size: 14px;
  color: #374151;
}
.main-area {
  padding: 20px;
  overflow-y: auto;
}
</style>
