<template>
  <div class="page">
    <div class="page-head">
      <div class="grow">
        <h1 class="page-title">账号管理</h1>
      </div>
      <el-button :loading="loading" @click="load">
        <el-icon><Refresh /></el-icon><span style="margin-left: 4px">刷新</span>
      </el-button>
    </div>

    <div class="card card-pad">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          class="toolbar-search"
          placeholder="搜索用户名 / 姓名 / 邮箱"
          clearable
          @keyup.enter="search"
          @clear="search"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="statusFilter" style="width: 130px" @change="search">
          <el-option label="全部状态" value="" />
          <el-option label="启用" value="1" />
          <el-option label="停用" value="0" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <div class="grow" />
        <span class="muted small">共 {{ total }} 个账号</span>
      </div>

      <el-table v-loading="loading" :data="rows" style="width: 100%" empty-text="没有匹配的账号">
        <el-table-column prop="id" label="ID" width="64" />
        <el-table-column prop="username" label="账号" min-width="120">
          <template #default="{ row }">
            <strong>{{ row.username }}</strong>
            <el-tag v-if="row.id === currentUserId" size="small" type="info" effect="plain" style="margin-left: 6px">我</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="realName" label="姓名" min-width="100" />
        <el-table-column prop="email" label="邮箱" min-width="170" show-overflow-tooltip />
        <el-table-column prop="phone" label="手机号" width="130">
          <template #default="{ row }">{{ row.phone || '-' }}</template>
        </el-table-column>
        <el-table-column label="角色" min-width="130">
          <template #default="{ row }">
            <el-tag
              v-for="role in row.roles"
              :key="role"
              size="small"
              :type="role === 'ADMIN' ? 'danger' : 'info'"
              effect="light"
              style="margin-right: 4px"
            >
              {{ roleLabel(role) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="USER_STATUS[row.status].type" effect="light">
              {{ USER_STATUS[row.status].label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="注册时间" width="130">
          <template #default="{ row }">{{ fmtDate(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="300" fixed="right">
          <template #default="{ row }">
            <el-tooltip :disabled="row.id !== currentUserId" content="不能停用自己的账号" placement="top">
              <el-switch
                :model-value="row.status === 1"
                :disabled="row.id === currentUserId"
                inline-prompt
                active-text="启用"
                inactive-text="停用"
                @change="(val) => toggleStatus(row, val)"
              />
            </el-tooltip>
            <el-tooltip :disabled="row.id !== currentUserId" content="不能修改自己的系统角色" placement="top">
              <el-button
                link
                :type="isAdmin(row) ? 'warning' : 'primary'"
                style="margin-left: 10px"
                :disabled="row.id === currentUserId"
                @click="switchRole(row)"
              >
                {{ isAdmin(row) ? '取消管理员' : '设为管理员' }}
              </el-button>
            </el-tooltip>
            <el-button link type="primary" style="margin-left: 10px" @click="resetPassword(row)">重置密码</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          background
          layout="total, sizes, prev, pager, next"
          :total="total"
          :page-sizes="[10, 20, 50]"
          @current-change="load"
          @size-change="onSizeChange"
        />
      </div>
    </div>

    <p class="muted small tip">
      提示：系统管理员只维护"账号、角色、配置、运行状态"四件事。团队负责人、项目负责人是业务身份，
      由成员关系决定，不是系统角色；管理员也不具备越权查看业务数据的能力 ——
      这是有意的设计，避免系统管理员成为业务数据的超级用户。
    </p>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '../api'
import { useAuthStore } from '../stores/auth'
import { USER_STATUS, fmtDate, roleLabel } from '../utils/format'

const auth = useAuthStore()
const currentUserId = auth.user ? auth.user.id : -1

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const keyword = ref('')
const statusFilter = ref('')
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await adminApi.page({
      page: page.value,
      size: size.value,
      keyword: keyword.value.trim() || undefined,
      status: statusFilter.value === '' ? undefined : Number(statusFilter.value)
    })
    rows.value = (data && data.records) || []
    total.value = (data && data.total) || 0
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function onSizeChange() {
  page.value = 1
  load()
}

async function toggleStatus(row, enabled) {
  const action = enabled ? '启用' : '停用'
  const warn = enabled
    ? '启用后该账号可以重新登录。'
    : '停用后该账号立即无法登录；已经签发的令牌也会在它下一次请求时失效（每个请求都会重新校验账号状态）。'
  try {
    await ElMessageBox.confirm(`确定要${action}账号「${row.username}」吗？${warn}`, `${action}账号`, {
      type: enabled ? 'info' : 'warning',
      confirmButtonText: action,
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  try {
    await adminApi.setStatus(row.id, enabled ? 1 : 0)
    ElMessage.success(`账号「${row.username}」已${action}`)
    await load()
  } catch (e) {

    await load()
  }
}

function isAdmin(row) {
  return Array.isArray(row.roles) && row.roles.includes('ADMIN')
}

async function switchRole(row) {
  const toAdmin = !isAdmin(row)
  const target = toAdmin ? 'ADMIN' : 'USER'
  const describe = toAdmin
    ? '授予后该账号可以进入系统管理后台，维护账号、角色、配置并查看运行状态。'
    : '收回后该账号将无法进入系统管理后台，但仍可正常参与团队与项目协作。'
  try {
    await ElMessageBox.confirm(`确定要把「${row.username}」设为${toAdmin ? '系统管理员' : '普通用户'}吗？${describe}`, '设置系统角色', {
      type: toAdmin ? 'warning' : 'info',
      confirmButtonText: '确定',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  await adminApi.setRole(row.id, target)
  ElMessage.success(`「${row.username}」已${toAdmin ? '授予管理员角色' : '设为普通用户'}`)
  await load()
}

async function resetPassword(row) {
  try {
    await ElMessageBox.confirm(
      `确定要把账号「${row.username}」的密码重置为默认密码吗？重置后请提醒本人登录并尽快修改。`,
      '重置密码',
      { type: 'warning', confirmButtonText: '重置', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  const password = await adminApi.resetPassword(row.id)
  ElMessageBox.alert(`默认密码：${password}`, `账号「${row.username}」的密码已重置`, {
    confirmButtonText: '知道了',
    type: 'success'
  })
}

onMounted(load)
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
  flex-wrap: wrap;
}
.toolbar-search { width: 260px; }
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
.tip { margin: 14px 2px 0; line-height: 1.7; }
</style>
