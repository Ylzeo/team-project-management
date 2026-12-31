<template>
  <div class="page">
    <div class="page-head">
      <div class="grow">
        <h1 class="page-title">个人中心</h1>
      </div>
    </div>

    <div class="profile-grid">
      <section class="card">
        <div class="card-head">
          <h3>账号信息</h3>
        </div>
        <div class="card-pad profile-body">
          <el-avatar :size="64" class="profile-avatar">{{ auth.initials }}</el-avatar>
          <h2 class="profile-name">{{ auth.displayName }}</h2>
          <p class="muted small profile-account">@{{ user.username || '—' }}</p>
          <div class="role-tags">
            <el-tag
              v-for="role in roleList"
              :key="role"
              size="small"
              effect="light"
              :type="role === 'ADMIN' ? 'danger' : 'primary'"
            >
              {{ roleLabel(role) }}
            </el-tag>
          </div>
          <dl class="meta-list profile-meta">
            <dt>邮箱</dt>
            <dd>{{ user.email || '—' }}</dd>
            <dt>手机号</dt>
            <dd>{{ user.phone || '—' }}</dd>
            <dt>注册时间</dt>
            <dd>{{ user.createTime ? fmtDateTime(user.createTime) : '—' }}</dd>
          </dl>
          <el-button class="w-full" :loading="refreshing" @click="refreshProfile">
            <el-icon><Refresh /></el-icon><span style="margin-left: 4px">刷新资料</span>
          </el-button>
        </div>
      </section>

      <section class="card">
        <div class="card-head">
          <h3>修改密码</h3>
        </div>
        <div class="card-pad">
          <p class="muted small password-tip">修改成功后需要使用新密码重新登录。</p>
          <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submitPassword">
            <el-form-item label="原密码" prop="oldPassword">
              <el-input
                v-model="form.oldPassword"
                type="password"
                show-password
                placeholder="请输入当前登录密码"
                autocomplete="current-password"
              />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input
                v-model="form.newPassword"
                type="password"
                show-password
                placeholder="6～20 位，建议字母与数字组合"
                autocomplete="new-password"
              />
            </el-form-item>
            <el-form-item label="确认新密码" prop="confirmPassword">
              <el-input
                v-model="form.confirmPassword"
                type="password"
                show-password
                placeholder="请再次输入新密码"
                autocomplete="new-password"
              />
            </el-form-item>
            <el-button type="primary" class="w-full" :loading="saving" @click="submitPassword">确认修改</el-button>
          </el-form>
        </div>
      </section>
    </div>

    <template v-if="!auth.isAdmin">
    <h2 class="section-title">协作概览</h2>

    <section v-loading="loading" class="overview">
      <div class="stat-grid">
        <div class="stat-card">
          <div class="stat-icon"><el-icon><OfficeBuilding /></el-icon></div>
          <div class="stat-value">{{ teams.length }}</div>
          <div class="stat-label">我加入的团队</div>
        </div>
        <div class="stat-card">
          <div class="stat-icon"><el-icon><FolderOpened /></el-icon></div>
          <div class="stat-value">{{ projects.length }}</div>
          <div class="stat-label">我参与的项目</div>
        </div>
        <div class="stat-card ok">
          <div class="stat-icon"><el-icon><Tickets /></el-icon></div>
          <div class="stat-value">{{ tasks.length }}</div>
          <div class="stat-label">我负责的任务</div>
        </div>
      </div>

      <div class="card">
        <div class="card-head">
          <h3>我的任务状态分布</h3>
          <div class="grow"></div>
          <span class="muted small">共 {{ tasks.length }} 项</span>
        </div>
        <div v-if="tasks.length" class="card-pad">
          <div class="status-grid">
            <div v-for="row in statusRows" :key="row.key" class="status-item">
              <div class="status-line">
                <span class="status-dot" :style="{ background: row.color }"></span>
                <span class="status-label">{{ row.label }}</span>
                <span class="status-value">{{ row.value }}<em>项</em></span>
              </div>
              <el-progress :percentage="row.percent" :color="row.color" :stroke-width="6" :show-text="false" />
            </div>
          </div>
          <p class="muted small warning-caption">
            另有 {{ taskStats.overdue }} 项逾期（包含在未完成任务中，不计入状态占比）。
          </p>
        </div>
        <div v-else class="empty-box">
          <el-icon><Tickets /></el-icon>
          <p>还没有分配给你的任务，去项目里认领一个吧</p>
        </div>
      </div>
    </section>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi, projectApi, taskApi, teamApi } from '../api'
import { useAuthStore } from '../stores/auth'
import { TASK_STATUS, WARNING_TYPE, fmtDateTime, roleLabel } from '../utils/format'

const router = useRouter()
const auth = useAuthStore()

const loading = ref(false)
const refreshing = ref(false)
const saving = ref(false)
const formRef = ref(null)
const tasks = ref([])
const teams = ref([])
const projects = ref([])
const form = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

const user = computed(() => auth.user || {})
const roleList = computed(() => {
  const roles = user.value.roles
  return Array.isArray(roles) && roles.length ? roles : ['USER']
})

const taskStats = computed(() => {
  const list = tasks.value
  return {
    total: list.length,
    todo: list.filter((task) => task.status === 'TODO').length,
    doing: list.filter((task) => task.status === 'DOING').length,
    done: list.filter((task) => task.status === 'DONE').length,
    overdue: list.filter((task) => task.overdue).length
  }
})

const statusRows = computed(() => {
  const total = taskStats.value.total
  const percentOf = (value) => (total ? Math.round((value * 100) / total) : 0)
  const rows = [
    { key: 'TODO', label: TASK_STATUS.TODO.label, color: TASK_STATUS.TODO.color, value: taskStats.value.todo },
    { key: 'DOING', label: TASK_STATUS.DOING.label, color: TASK_STATUS.DOING.color, value: taskStats.value.doing },
    { key: 'DONE', label: TASK_STATUS.DONE.label, color: TASK_STATUS.DONE.color, value: taskStats.value.done },
  ]
  return rows.map((row) => ({ ...row, percent: percentOf(row.value) }))
})

function validateConfirm(rule, value, callback) {
  if (!value) {
    callback(new Error('请再次输入新密码'))
  } else if (value !== form.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const rules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '新密码长度需为 6～20 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    { validator: validateConfirm, trigger: 'blur' }
  ]
}

async function load() {
  loading.value = true
  try {

    const profile = auth.fetchMe().catch(() => null)

    if (auth.isAdmin) {
      await profile
      return
    }
    const [taskList, teamList, projectList] = await Promise.all([
      taskApi.my().catch(() => []),
      teamApi.list().catch(() => []),
      projectApi.list().catch(() => [])
    ])
    await profile
    tasks.value = taskList || []
    teams.value = teamList || []
    projects.value = projectList || []
  } finally {
    loading.value = false
  }
}

async function refreshProfile() {
  if (refreshing.value) return
  refreshing.value = true
  try {
    await auth.fetchMe()
    ElMessage.success('资料已刷新')
  } catch (e) {

  } finally {
    refreshing.value = false
  }
}

async function submitPassword() {
  if (!formRef.value || saving.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    await authApi.changePassword({
      oldPassword: form.oldPassword,
      newPassword: form.newPassword,
      confirmPassword: form.confirmPassword
    })
    ElMessage.success('密码修改成功，请重新登录')
    if (formRef.value) formRef.value.resetFields()
    await auth.logout()
    await router.replace('/login')
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.profile-grid {
  display: grid;
  grid-template-columns: minmax(280px, 340px) minmax(320px, 1fr);
  gap: 18px;
  align-items: start;
}
.profile-body { text-align: center; }
.profile-avatar {
  background: var(--brand);
  color: #fff;
  font-size: 24px;
  font-weight: 700;
  letter-spacing: 1px;
  box-shadow: 0 6px 18px rgba(79, 110, 247, 0.28);
  margin-bottom: 12px;
}
.profile-name { margin: 0 0 4px; font-size: 19px; font-weight: 650; }
.profile-account { margin: 0 0 14px; }
.role-tags { display: flex; gap: 6px; justify-content: center; flex-wrap: wrap; margin-bottom: 18px; }
.profile-meta {
  text-align: left;
  margin: 0 0 18px;
  padding-top: 14px;
  border-top: 1px dashed var(--border);
}
.profile-meta dd { word-break: break-all; }
.password-tip { margin: 0 0 18px; }
.warning-caption { margin: 16px 0 0; }
.section-title { margin: 26px 0 14px; font-size: 16px; font-weight: 600; }
.status-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(180px, 1fr));
  gap: 14px 28px;
}
.status-line { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; font-size: 13px; }
.status-dot { width: 8px; height: 8px; flex: 0 0 8px; border-radius: 50%; }
.status-label { color: var(--ink-2); }
.status-value { margin-left: auto; font-weight: 600; }
.status-value em { font-style: normal; font-weight: 400; color: var(--muted); margin-left: 2px; }
@media (max-width: 900px) {
  .profile-grid { grid-template-columns: 1fr; }
  .status-grid { grid-template-columns: 1fr; }
}
</style>
