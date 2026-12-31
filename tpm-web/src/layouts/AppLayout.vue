<template>
  <div class="app-shell">
    <aside class="sidebar" :class="{ collapsed }">
      <div class="brand">
        <div class="brand-logo">T</div>
        <div v-show="!collapsed">
          <div class="brand-name">团队项目管理</div>
          <span class="brand-sub">TEAM WORKSPACE</span>
        </div>
      </div>
      <el-menu
        class="side-menu"
        :default-active="activeMenu"

        :collapse="collapsed"
        router
        background-color="transparent"
        text-color="#aab6d3"
        active-text-color="#ffffff"
      >

        <template v-if="!auth.isAdmin">
          <el-menu-item index="/">
            <el-icon><Odometer /></el-icon>
            <template #title>工作台</template>
          </el-menu-item>
          <el-menu-item index="/teams">
            <el-icon><User /></el-icon>
            <template #title>团队管理</template>
          </el-menu-item>
          <el-menu-item index="/projects">
            <el-icon><FolderOpened /></el-icon>
            <template #title>项目管理</template>
          </el-menu-item>
          <el-menu-item index="/my-tasks">
            <el-icon><Tickets /></el-icon>
            <template #title>我的任务</template>
          </el-menu-item>
          <el-menu-item index="/warnings">
            <el-icon><Bell /></el-icon>
            <template #title>预警中心</template>
          </el-menu-item>
        </template>
        <el-menu-item v-if="auth.isAdmin" index="/admin/users">
          <el-icon><UserFilled /></el-icon>
          <template #title>账号管理</template>
        </el-menu-item>
        <el-menu-item v-if="auth.isAdmin" index="/admin/system">
          <el-icon><Monitor /></el-icon>
          <template #title>系统配置与监控</template>
        </el-menu-item>
        <el-menu-item index="/profile">
          <el-icon><User /></el-icon>
          <template #title>个人中心</template>
        </el-menu-item>
      </el-menu>
    </aside>

    <section class="main">
      <header class="topbar">
        <button class="icon-btn" title="折叠菜单" @click="toggleCollapse">
          <el-icon :size="18"><Fold v-if="!collapsed" /><Expand v-else /></el-icon>
        </button>
        <div class="topbar-title">{{ route.meta.title || '工作台' }}</div>
        <div class="topbar-spacer"></div>
        <el-tooltip v-if="!auth.isAdmin" content="预警中心" placement="bottom">
          <el-badge :value="warningCount" :max="99" :hidden="warningCount === 0" class="bell-badge">
            <button class="icon-btn" @click="router.push('/warnings')">
              <el-icon :size="18"><Bell /></el-icon>
            </button>
          </el-badge>
        </el-tooltip>
        <el-dropdown trigger="click" @command="onUserCommand">
          <div class="user-chip">
            <el-avatar :size="32" class="user-avatar">{{ auth.initials }}</el-avatar>
            <div class="user-meta">
              <strong>{{ auth.displayName }}</strong>
              <span>{{ auth.isAdmin ? '系统管理员' : '项目成员' }}</span>
            </div>
            <el-icon :size="13"><ArrowDown /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人中心</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </header>

      <main class="content">
        <router-view v-slot="{ Component }">
          <component :is="Component" :key="route.fullPath" />
        </router-view>
      </main>
    </section>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useAuthStore } from '../stores/auth'
import { useWarningStore } from '../stores/warnings'
import { subscribeWarnings } from '../utils/warningsEvents'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const warningStore = useWarningStore()

const collapsed = ref(localStorage.getItem('tpm_sidebar_collapsed') === '1')
const warningCount = computed(() => warningStore.count)
const WARNING_REFRESH_INTERVAL = 30000
let warningTimer = null
let unsubscribeWarnings = null

const activeMenu = computed(() => {
  const path = route.path
  if (path.startsWith('/teams')) return '/teams'
  if (path.startsWith('/projects')) return '/projects'
  return path || '/'
})

function toggleCollapse() {
  collapsed.value = !collapsed.value
  localStorage.setItem('tpm_sidebar_collapsed', collapsed.value ? '1' : '0')
}

function loadWarnings() {
  if (!auth.isLoggedIn || auth.isAdmin) {
    warningStore.clear()
    return Promise.resolve()
  }
  return warningStore.refresh()
}

function loadWarningsWhenVisible() {
  if (document.visibilityState === 'visible') loadWarnings()
}

async function onUserCommand(command) {
  if (command === 'profile') {
    router.push('/profile')
    return
  }
  if (command === 'logout') {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', { type: 'warning' })
    await auth.logout()
    router.replace('/login')
  }
}

watch(() => route.path, loadWarnings)
watch(() => [auth.isLoggedIn, auth.isAdmin], loadWarnings)
onMounted(() => {
  loadWarnings()
  unsubscribeWarnings = subscribeWarnings(loadWarnings)
  warningTimer = window.setInterval(loadWarningsWhenVisible, WARNING_REFRESH_INTERVAL)
  window.addEventListener('focus', loadWarningsWhenVisible)
  document.addEventListener('visibilitychange', loadWarningsWhenVisible)
})
onBeforeUnmount(() => {
  if (warningTimer) window.clearInterval(warningTimer)
  if (unsubscribeWarnings) unsubscribeWarnings()
  window.removeEventListener('focus', loadWarningsWhenVisible)
  document.removeEventListener('visibilitychange', loadWarningsWhenVisible)
})
</script>

<style scoped>
.user-avatar { background: var(--brand); font-weight: 600; }
.bell-badge :deep(.el-badge__content) { top: 6px; right: 8px; }
</style>
