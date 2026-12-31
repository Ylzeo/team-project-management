<template>
  <div class="page">
    <div class="page-head">
      <div class="grow">
        <h1 class="page-title">我的任务</h1>
      </div>
      <div class="head-summary">
        共 <strong>{{ stats.total }}</strong> 个任务，其中
        <span class="text-danger">{{ stats.overdue }}</span> 个已逾期
      </div>
      <el-button :loading="loading" @click="load">
        <el-icon><Refresh /></el-icon><span style="margin-left: 4px">刷新</span>
      </el-button>
    </div>

    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-icon"><el-icon><Clock /></el-icon></div>
        <div class="stat-value">{{ stats.todo }}</div>
        <div class="stat-label">待处理</div>
      </div>
      <div class="stat-card">
        <div class="stat-icon"><el-icon><Loading /></el-icon></div>
        <div class="stat-value">{{ stats.doing }}</div>
        <div class="stat-label">进行中</div>
      </div>
      <div class="stat-card ok">
        <div class="stat-icon"><el-icon><CircleCheck /></el-icon></div>
        <div class="stat-value">{{ stats.done }}</div>
        <div class="stat-label">已完成</div>
      </div>
      <div class="stat-card danger">
        <div class="stat-icon"><el-icon><WarningFilled /></el-icon></div>
        <div class="stat-value">{{ stats.overdue }}<em>逾期</em></div>
        <div class="stat-label">需要尽快处理</div>
      </div>
    </div>

    <div class="toolbar">
      <el-radio-group v-model="statusFilter">
        <el-radio-button value="">全部</el-radio-button>
        <el-radio-button value="TODO">待处理</el-radio-button>
        <el-radio-button value="DOING">进行中</el-radio-button>
        <el-radio-button value="DONE">已完成</el-radio-button>
      </el-radio-group>
      <div class="switch-item">
        <el-switch v-model="overdueOnly" />
        <span>只看逾期</span>
      </div>
      <div class="switch-item">
        <el-switch v-model="sortByDue" />
        <span>按截止时间排序</span>
      </div>
      <div class="grow"></div>
      <span class="muted small">当前显示 {{ filteredTasks.length }} 条</span>
    </div>

    <div class="card table-card" v-loading="loading" element-loading-text="正在加载任务...">
      <el-table v-if="filteredTasks.length" :data="filteredTasks" style="width: 100%" @row-click="openTask">
        <el-table-column label="任务" min-width="240">
          <template #default="{ row }">
            <div class="task-name" :class="{ done: row.status === 'DONE' }">{{ row.taskName }}</div>
            <div class="muted small task-project">{{ row.projectName || '未归属项目' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="优先级" width="105">
          <template #default="{ row }">
            <el-tag :type="priorityMeta(row.priority).type" effect="light" size="small">
              {{ priorityMeta(row.priority).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="92">
          <template #default="{ row }">
            <el-tag :type="statusMeta(row.status).type" effect="plain" size="small">
              {{ statusMeta(row.status).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="截止时间" width="166">
          <template #default="{ row }">
            <span :class="dueClass(row)">{{ row.dueDate ? fmtDateTime(row.dueDate) : '未设置' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="预警" width="96">
          <template #default="{ row }">
            <el-tag v-if="row.status !== 'DONE' && row.overdue" type="danger" effect="light" size="small">已逾期</el-tag>
            <el-tag v-else-if="row.status !== 'DONE' && row.dueSoon" type="warning" effect="light" size="small">即将到期</el-tag>
            <span v-else class="muted small">—</span>
          </template>
        </el-table-column>
        <el-table-column label="完成时间" width="160">
          <template #default="{ row }">
            <span :class="{ 'muted small': !row.completeTime }">{{ row.completeTime ? fmtDateTime(row.completeTime) : '未完成' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="196" align="right">
          <template #default="{ row }">
            <div class="table-actions" style="justify-content: flex-end">
              <el-button link type="primary" size="small" @click.stop="openTask(row)">查看详情</el-button>
              <el-button
                :type="nextMeta(row.status).type"
                size="small"
                plain
                :loading="updatingId === row.id"
                @click.stop="advance(row)"
              >
                {{ nextMeta(row.status).label }}
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div v-else-if="!loading" class="empty-box">
        <el-icon><Tickets /></el-icon>
        <template v-if="!tasks.length">
          <p>还没有分配给你的任务，去项目里认领一个吧</p>
          <el-button type="primary" @click="router.push('/projects')">去项目列表</el-button>
        </template>
        <template v-else>
          <p>当前筛选条件下没有任务，换个条件试试</p>
          <el-button @click="resetFilters">重置筛选</el-button>
        </template>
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
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { taskApi } from '../api'
import { PRIORITY, TASK_STATUS, fmtDateTime } from '../utils/format'
import TaskDrawer from '../components/TaskDrawer.vue'
import TaskFormDialog from '../components/TaskFormDialog.vue'

const router = useRouter()
const tasks = ref([])
const loading = ref(false)
const statusFilter = ref('')
const overdueOnly = ref(false)
const sortByDue = ref(true)
const drawerVisible = ref(false)
const activeTaskId = ref(null)
const updatingId = ref(null)
const taskFormVisible = ref(false)
const editingTask = ref(null)

const STEP = {
  TODO: { status: 'DOING', label: '开始', type: 'primary' },
  DOING: { status: 'DONE', label: '完成', type: 'success' },
  DONE: { status: 'TODO', label: '重新打开', type: 'info' }
}

const stats = computed(() => {
  const list = tasks.value
  return {
    total: list.length,
    todo: list.filter((task) => task.status === 'TODO').length,
    doing: list.filter((task) => task.status === 'DOING').length,
    done: list.filter((task) => task.status === 'DONE').length,
    overdue: list.filter((task) => task.overdue).length
  }
})

const filteredTasks = computed(() => {
  let list = tasks.value
  if (statusFilter.value) {
    list = list.filter((task) => task.status === statusFilter.value)
  }
  if (overdueOnly.value) {
    list = list.filter((task) => task.overdue)
  }
  if (!sortByDue.value) return list
  return list.slice().sort((a, b) => {
    if (!a.dueDate && !b.dueDate) return 0
    if (!a.dueDate) return 1
    if (!b.dueDate) return -1
    return String(a.dueDate).localeCompare(String(b.dueDate))
  })
})

function statusMeta(status) {
  return TASK_STATUS[status] || { label: status || '-', type: 'info' }
}

function priorityMeta(priority) {
  return PRIORITY[priority] || { label: priority || '-', type: 'info' }
}

function nextMeta(status) {
  return STEP[status] || STEP.TODO
}

function dueClass(row) {
  if (row.status === 'DONE') return ''
  if (row.overdue) return 'text-danger'
  if (row.dueSoon) return 'text-warn'
  return ''
}

async function load() {
  loading.value = true
  try {
    tasks.value = (await taskApi.my()) || []
  } catch (e) {

  } finally {
    loading.value = false
  }
}

function openTask(row) {
  activeTaskId.value = row.id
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

function resetFilters() {
  statusFilter.value = ''
  overdueOnly.value = false
  sortByDue.value = true
}

async function advance(row) {
  const step = STEP[row.status]
  if (!step) return
  updatingId.value = row.id
  try {
    const updated = await taskApi.updateStatus(row.id, step.status)
    const index = tasks.value.findIndex((task) => task.id === row.id)
    if (index >= 0) {
      tasks.value[index] = updated && updated.id ? updated : Object.assign({}, tasks.value[index], { status: step.status })
    }
    const label = step.status === 'DOING' ? '任务已开始处理' : step.status === 'DONE' ? '任务已完成' : '任务已重新打开'
    ElMessage.success(label)
  } finally {
    updatingId.value = null
  }
}

onMounted(load)
</script>

<style scoped>
.head-summary {
  align-self: center;
  font-size: 12.5px;
  color: var(--muted);
  white-space: nowrap;
}
.head-summary strong { color: var(--ink); font-weight: 600; }
.switch-item {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  font-size: 13px;
  color: var(--ink-2);
  cursor: pointer;
}
.table-card { min-height: 220px; }
.task-name { font-size: 13px; font-weight: 600; line-height: 1.5; }
.task-name.done { color: var(--muted); font-weight: 500; text-decoration: line-through; }
.task-project { margin-top: 3px; }
:deep(.el-table__row) { cursor: pointer; }
</style>
