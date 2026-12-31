<template>
  <div class="page">
    <div class="page-head">
      <div class="grow">
        <h1 class="page-title">预警中心</h1>
      </div>
      <el-button :loading="loading" @click="load">
        <el-icon><Refresh /></el-icon><span style="margin-left: 4px">刷新</span>
      </el-button>
    </div>

    <div class="stat-grid">
      <div class="stat-card danger">
        <div class="stat-icon"><el-icon><WarningFilled /></el-icon></div>
        <div class="stat-value">{{ overdueCount }}</div>
        <div class="stat-label">已逾期</div>
      </div>
      <div class="stat-card warn">
        <div class="stat-icon"><el-icon><AlarmClock /></el-icon></div>
        <div class="stat-value">{{ soonCount }}</div>
        <div class="stat-label">即将到期</div>
      </div>
      <div class="stat-card">
        <div class="stat-icon"><el-icon><Bell /></el-icon></div>
        <div class="stat-value">{{ currentList.length }}</div>
        <div class="stat-label">预警合计</div>
      </div>
    </div>

    <div class="card">
      <el-tabs v-model="activeTab" class="warn-tabs">
        <el-tab-pane label="我的预警" name="my">
          <div class="warn-toolbar">
            <el-radio-group v-model="typeFilter" size="small">
              <el-radio-button value="">全部</el-radio-button>
              <el-radio-button value="OVERDUE">已逾期</el-radio-button>
              <el-radio-button value="DUE_SOON">即将到期</el-radio-button>
            </el-radio-group>
            <el-select v-model="assigneeFilter" clearable placeholder="全部负责人" size="small" style="width: 160px">
              <el-option v-for="name in assigneeOptions" :key="name" :label="name" :value="name" />
            </el-select>
            <div class="grow"></div>
            <span class="muted small">共 {{ filtered.length }} 条</span>
          </div>
        </el-tab-pane>

        <el-tab-pane label="团队预警" name="team">
          <div class="warn-toolbar">
            <el-select v-model="teamId" clearable placeholder="请选择团队" size="small" style="width: 190px">
              <el-option v-for="team in teams" :key="team.id" :label="team.teamName" :value="team.id" />
            </el-select>
            <el-radio-group v-model="typeFilter" size="small">
              <el-radio-button value="">全部</el-radio-button>
              <el-radio-button value="OVERDUE">已逾期</el-radio-button>
              <el-radio-button value="DUE_SOON">即将到期</el-radio-button>
            </el-radio-group>
            <el-select v-model="assigneeFilter" clearable placeholder="全部负责人" size="small" style="width: 160px">
              <el-option v-for="name in assigneeOptions" :key="name" :label="name" :value="name" />
            </el-select>
            <div class="grow"></div>
            <span class="muted small">共 {{ filtered.length }} 条</span>
          </div>
        </el-tab-pane>
      </el-tabs>

      <div v-loading="loading" element-loading-text="加载中..." class="warn-body">
        <el-table
          v-if="filtered.length"
          :data="filtered"
          class="warn-table"
          style="width: 100%"
          :row-class-name="rowClassName"
          @row-click="openTask"
        >
          <el-table-column label="任务" min-width="210">
            <template #default="{ row }">
              <el-link type="primary" :underline="false" class="task-link" @click.stop="openTask(row)">
                {{ row.taskName }}
              </el-link>
            </template>
          </el-table-column>
          <el-table-column label="所属项目" min-width="150">
            <template #default="{ row }">
              <router-link v-if="row.projectId" :to="'/projects/' + row.projectId" @click.stop>
                {{ row.projectName }}
              </router-link>
              <span v-else class="muted">-</span>
            </template>
          </el-table-column>
          <el-table-column label="优先级" width="90">
            <template #default="{ row }">
              <el-tag :type="priorityMeta(row.priority).type" effect="light" size="small">
                {{ priorityMeta(row.priority).short }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="statusMeta(row.status).type" effect="plain" size="small">
                {{ statusMeta(row.status).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="截止时间" width="165">
            <template #default="{ row }">
              <span :class="{ 'text-danger': row.warningType === 'OVERDUE' }">{{ fmtDateTime(row.dueDate) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="剩余时间" width="125">
            <template #default="{ row }">
              <span :class="{ 'text-danger': row.warningType === 'OVERDUE' }">{{ remainText(row.remainHours) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="类型" width="110">
            <template #default="{ row }">
              <el-tag :type="warningMeta(row.warningType).type" effect="light" size="small">
                {{ warningMeta(row.warningType).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="负责人" width="110">
            <template #default="{ row }">{{ row.assigneeName || '待认领' }}</template>
          </el-table-column>
        </el-table>

        <div v-else-if="activeTab === 'team' && !teamId" class="empty-box">
          <el-icon><OfficeBuilding /></el-icon>
          <p>{{ teams.length ? '请选择一个团队，查看该团队的逾期与临期任务' : '还没有加入任何团队' }}</p>
          <span v-if="teams.length" class="muted small">选定团队后，这里会汇总该团队所有项目的预警任务。</span>
          <el-button v-else type="primary" size="small" @click="router.push('/teams')">去创建或加入团队</el-button>
        </div>

        <div v-else-if="!currentList.length" class="empty-box">
          <el-icon><CircleCheck /></el-icon>
          <p>当前没有逾期或临期任务，进度很健康 🎉</p>
          <span class="muted small">继续保持节奏，按计划推进手里的任务就好。</span>
        </div>

        <div v-else class="empty-box">
          <el-icon><Filter /></el-icon>
          <p>没有符合筛选条件的预警任务</p>
          <span class="muted small">试试切换预警类型，或清空负责人筛选。</span>
        </div>
      </div>
    </div>

    <TaskDrawer
      v-model="drawerVisible"
      :task-id="activeTaskId"
      :project-members="[]"
      :can-manage-project="false"
      @changed="load"
      @edit="openEditTask"
    />

    <TaskFormDialog
      v-model="taskFormVisible"
      :project-id="editingTask ? editingTask.projectId : null"
      :task="editingTask"
      @saved="onTaskSaved"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { teamApi, warningApi } from '../api'
import { PRIORITY, TASK_STATUS, WARNING_TYPE, fmtDateTime, remainText } from '../utils/format'
import TaskDrawer from '../components/TaskDrawer.vue'
import TaskFormDialog from '../components/TaskFormDialog.vue'

const router = useRouter()
const activeTab = ref('my')
const myWarnings = ref([])
const teamWarnings = ref([])
const teams = ref([])
const teamId = ref(null)
const loading = ref(false)
const typeFilter = ref('')
const assigneeFilter = ref('')
const drawerVisible = ref(false)
const activeTaskId = ref(null)
const taskFormVisible = ref(false)
const editingTask = ref(null)

const currentList = computed(() => {
  const list = activeTab.value === 'my' ? myWarnings.value : teamWarnings.value
  return list.slice().sort((a, b) => (a.remainHours ?? 0) - (b.remainHours ?? 0))
})

const overdueCount = computed(() => currentList.value.filter((item) => item.warningType === 'OVERDUE').length)
const soonCount = computed(() => currentList.value.filter((item) => item.warningType === 'DUE_SOON').length)

const assigneeOptions = computed(() => {
  const names = currentList.value.map((item) => item.assigneeName || '待认领')
  return Array.from(new Set(names))
})

const filtered = computed(() => {
  return currentList.value.filter((item) => {
    if (typeFilter.value && item.warningType !== typeFilter.value) return false
    if (assigneeFilter.value && (item.assigneeName || '待认领') !== assigneeFilter.value) return false
    return true
  })
})

function priorityMeta(priority) {
  return PRIORITY[priority] || { label: priority || '-', short: priority || '-', type: 'info' }
}

function statusMeta(status) {
  return TASK_STATUS[status] || { label: status || '-', type: 'info' }
}

function warningMeta(type) {
  return WARNING_TYPE[type] || { label: type || '-', type: 'info' }
}

function rowClassName({ row }) {
  return row.warningType === 'OVERDUE' ? 'row-overdue' : ''
}

async function load() {
  loading.value = true
  try {
    if (activeTab.value === 'my') {
      myWarnings.value = (await warningApi.my()) || []
    } else if (teamId.value) {
      teamWarnings.value = (await warningApi.team(teamId.value)) || []
    } else {
      teamWarnings.value = []
    }
  } catch (e) {

  } finally {
    loading.value = false
  }
}

function openTask(row) {
  activeTaskId.value = row.taskId
  drawerVisible.value = true
}

function openEditTask(task) {
  if (!task) return
  drawerVisible.value = false
  editingTask.value = task
  taskFormVisible.value = true
}

async function onTaskSaved() {
  taskFormVisible.value = false
  editingTask.value = null
  await load()
}

watch(activeTab, () => {
  typeFilter.value = ''
  assigneeFilter.value = ''
  if (activeTab.value === 'team' && !teamId.value) {
    teamWarnings.value = []
    return
  }
  load()
})

watch(teamId, () => {
  typeFilter.value = ''
  assigneeFilter.value = ''
  load()
})

watch(assigneeOptions, (options) => {
  if (assigneeFilter.value && !options.includes(assigneeFilter.value)) assigneeFilter.value = ''
})

onMounted(async () => {
  try {
    teams.value = (await teamApi.list()) || []
  } catch (e) {
    teams.value = []
  }
  await load()
})
</script>

<style scoped>
.warn-tabs :deep(.el-tabs__header) {
  margin: 0;
  padding: 6px 22px 0;
  border-bottom: 1px solid var(--border);
}
.warn-tabs :deep(.el-tabs__nav-wrap::after) { display: none; }
.warn-tabs :deep(.el-tabs__content) { padding: 14px 22px 0; }
.warn-toolbar { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
.warn-toolbar .grow { flex: 1; }
.warn-body { min-height: 200px; }
.task-link { font-weight: 600; font-size: 13px; }
.config-code {
  background: #f2f5fd;
  border: 1px solid var(--border);
  border-radius: 5px;
  padding: 1px 5px;
  font-size: 12px;
  font-family: 'JetBrains Mono', Consolas, monospace;
  color: var(--ink-2);
}
.warn-table :deep(.row-overdue) { background: #fff1f0; }
.warn-table :deep(.row-overdue > td.el-table__cell) { background: #fff1f0; }
.warn-table :deep(.row-overdue:hover > td.el-table__cell) { background: #ffe9e7; }
</style>
