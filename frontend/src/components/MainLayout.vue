<template>
  <div class="app-shell">
    <aside class="sidebar">
      <div class="brand">
        <div class="brand-mark"><el-icon><Cpu /></el-icon></div>
        <div><strong>LabFlow</strong><span>实验设备管理系统</span></div>
      </div>
      <nav class="nav-list">
        <router-link v-for="item in menus" :key="item.path" :to="item.path" class="nav-item">
          <el-icon><component :is="item.icon" /></el-icon><span>{{ item.label }}</span>
        </router-link>
      </nav>
      <div class="sidebar-foot">
        <div class="status-dot"></div>
        <div><strong>服务运行正常</strong><span>Equipment Service v1.0</span></div>
      </div>
    </aside>
    <section class="main-area">
      <header class="topbar">
        <div>
          <p class="eyebrow">LABORATORY OPERATIONS</p>
          <h1>{{ route.meta.title }}</h1>
        </div>
        <div class="topbar-actions">
          <div class="date-chip"><el-icon><Calendar /></el-icon>{{ today }}</div>
          <el-dropdown trigger="click" @command="handleCommand">
            <button class="user-chip">
              <span class="avatar">{{ auth.user?.username?.slice(0, 1).toUpperCase() }}</span>
              <span class="user-copy"><strong>{{ auth.user?.username }}</strong><small>{{ auth.roleLabel }}</small></span>
              <el-icon><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu><el-dropdown-item command="logout" :icon="SwitchButton">退出登录</el-dropdown-item></el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>
      <main class="page-content"><router-view /></main>
    </section>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { SwitchButton } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const today = new Intl.DateTimeFormat('zh-CN', { month: 'long', day: 'numeric', weekday: 'short' }).format(new Date())
const menus = computed(() => [
  { path: '/dashboard', label: '工作台', icon: 'Odometer' },
  { path: '/equipment', label: auth.isAdmin ? '设备管理' : '设备查询', icon: 'Monitor' },
  { path: '/my-requests', label: '我的借用', icon: 'Tickets' },
  ...(auth.isAdmin ? [{ path: '/requests', label: '借用审批', icon: 'Files' }] : [])
])
async function handleCommand(command) {
  if (command !== 'logout') return
  await ElMessageBox.confirm('确定要退出当前账号吗？', '退出登录', { type: 'warning' })
  auth.logout()
  router.replace('/login')
}
</script>
