<template>
  <el-drawer
    :model-value="modelValue"
    :with-header="false"
    size="620px"
    class="task-drawer"
    @update:model-value="onVisible"
    @open="load"
  >
    <div v-if="task" class="drawer-body">
      <header class="drawer-head">
        <div class="flex-center gap-8" style="flex-wrap: wrap">
          <el-tag :type="statusMeta.type" effect="dark" round>{{ statusMeta.label }}</el-tag>
          <el-tag :type="priorityMeta.type" effect="plain" round>{{ priorityMeta.label }}</el-tag>
          <el-tag v-if="task.overdue" type="danger" effect="light" round>已逾期</el-tag>
          <el-tag v-else-if="task.dueSoon" type="warning" effect="light" round>即将到期</el-tag>
        </div>
        <button class="icon-btn" @click="onVisible(false)">
          <el-icon :size="18"><Close /></el-icon>
        </button>
      </header>

      <div class="drawer-scroll">
        <h2 class="drawer-title">{{ task.taskName }}</h2>
        <div class="drawer-sub">
          <span>{{ task.projectName }}</span>
          <span class="dot"></span>
          <span>由 {{ task.creatorName || '-' }} 创建于 {{ fmtDateTime(task.createTime) }}</span>
        </div>

        <div class="status-bar">
          <span class="status-label">推进状态</span>
          <el-radio-group :model-value="task.status" :disabled="statusSaving" @change="changeStatus">
            <el-radio-button value="TODO">待处理</el-radio-button>
            <el-radio-button value="DOING">进行中</el-radio-button>
            <el-radio-button value="DONE">已完成</el-radio-button>
          </el-radio-group>
          <span v-if="!canEdit" class="muted small">只有负责人、创建者或项目负责人可以推进</span>
        </div>

        <section class="drawer-section">
          <h3>任务信息</h3>
          <dl class="meta-list">
            <dt>负责人</dt>
            <dd>
              <el-select
                v-if="canAssign"
                :model-value="task.assigneeId"
                clearable
                placeholder="待认领"
                size="small"
                style="width: 200px"
                :disabled="assignSaving"
                @change="changeAssignee"
              >
                <el-option
                  v-for="member in assignableMembers"
                  :key="member.userId"
                  :label="member.realName || member.username"
                  :value="member.userId"
                />
              </el-select>
              <span v-else>{{ task.assigneeName || '待认领' }}</span>
            </dd>
            <dt>截止时间</dt>
            <dd :class="{ 'text-danger': task.overdue, 'text-warn': task.dueSoon }">{{ fmtDateTime(task.dueDate) }}</dd>
            <dt>完成时间</dt>
            <dd>{{ fmtDateTime(task.completeTime) }}</dd>
            <dt>所属项目</dt>
            <dd>
              <router-link v-if="task.projectId" :to="'/projects/' + task.projectId">{{ task.projectName }}</router-link>
            </dd>
          </dl>
        </section>

        <section class="drawer-section">
          <h3>任务描述</h3>
          <div v-if="task.description" class="task-desc">{{ task.description }}</div>
          <div v-else class="muted small">暂无描述</div>
        </section>

        <section class="drawer-section">
          <h3>评论 <span class="count-pill">{{ comments.length }}</span></h3>
          <div v-if="comments.length">
            <div v-for="comment in comments" :key="comment.id" class="comment-item">
              <el-avatar :size="30" class="comment-avatar">{{ initial(comment.realName || comment.username) }}</el-avatar>
              <div class="comment-body">
                <div class="comment-head">
                  <strong>{{ comment.realName || comment.username }}</strong>
                  <span>{{ fromNow(comment.createTime) }}</span>
                  <span
                    v-if="comment.userId === myId || canManageProject"
                    class="comment-del"
                    @click="removeComment(comment)"
                  >删除</span>
                </div>
                <div class="comment-text">{{ comment.content }}</div>
              </div>
            </div>
          </div>
          <div v-else class="muted small" style="padding: 6px 0 12px">还没有评论，来说两句吧。</div>
          <div class="comment-form">
            <el-input
              v-model="commentText"
              type="textarea"
              :rows="2"
              maxlength="500"
              show-word-limit
              placeholder="补充进展、遇到的问题或验收说明"
            />
            <el-button type="primary" size="small" :loading="commentSaving" @click="submitComment">发表评论</el-button>
          </div>
        </section>

        <section class="drawer-section">
          <h3>操作历史</h3>
          <el-timeline v-if="history.length" class="history-timeline">
            <el-timeline-item
              v-for="item in history"
              :key="item.id"
              :timestamp="fmtDateTime(item.createTime)"
              placement="top"
              :type="historyType(item.action)"
            >
              <div class="history-item">
                <div class="h-text">
                  <strong>{{ item.operatorName || '系统' }}</strong>
                  <span>{{ historyText(item) }}</span>
                </div>
              </div>
            </el-timeline-item>
          </el-timeline>
          <div v-else class="muted small">暂无历史记录</div>
        </section>
      </div>

      <footer class="drawer-foot">
        <el-button :disabled="!canEdit" @click="emit('edit', task)">编辑任务</el-button>
        <el-button type="danger" plain :disabled="!canAssign" @click="removeTask">删除</el-button>
        <div style="flex: 1"></div>
        <el-button type="primary" plain @click="onVisible(false)">关闭</el-button>
      </footer>
    </div>
    <div v-else class="drawer-loading">
      <el-skeleton :rows="8" animated />
    </div>
  </el-drawer>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { projectApi, taskApi } from '../api'
import { useAuthStore } from '../stores/auth'
import { PRIORITY, TASK_STATUS, fmtDateTime, fromNow } from '../utils/format'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  taskId: { type: [Number, String], default: null },
  projectMembers: { type: Array, default: () => [] },
  canManageProject: { type: Boolean, default: false }
})

const emit = defineEmits(['update:modelValue', 'changed', 'edit'])

const auth = useAuthStore()
const myId = computed(() => (auth.user ? auth.user.id : null))
const task = ref(null)
const comments = ref([])
const history = ref([])
const internalMembers = ref([])
const commentText = ref('')
const commentSaving = ref(false)
const statusSaving = ref(false)
const assignSaving = ref(false)

const statusMeta = computed(() => TASK_STATUS[task.value ? task.value.status : 'TODO'] || TASK_STATUS.TODO)
const priorityMeta = computed(() => PRIORITY[task.value ? task.value.priority : 'MEDIUM'] || PRIORITY.MEDIUM)
function isCurrentUser(id) {
  return id !== null && id !== undefined && myId.value !== null && myId.value !== undefined
    && String(id) === String(myId.value)
}
const canEdit = computed(() => {
  if (!task.value) return false
  return isCurrentUser(task.value.creatorId) || isCurrentUser(task.value.assigneeId) || props.canManageProject
})
const canAssign = computed(() => {
  if (!task.value) return false
  return isCurrentUser(task.value.creatorId) || props.canManageProject
})
const assignableMembers = computed(() => {
  return props.projectMembers && props.projectMembers.length ? props.projectMembers : internalMembers.value
})

const ACTION_LABEL = {
  CREATE: '创建了任务',
  UPDATE: '修改了任务',
  STATUS: '更新了任务状态',
  ASSIGN: '调整了负责人',
  COMMENT: '发表了评论',
  DELETE: '删除了任务'
}

function initial(name) {
  return (name || '?').slice(0, 1).toUpperCase()
}

function onVisible(value) {
  emit('update:modelValue', value)
}

async function load() {
  if (!props.taskId) return
  task.value = null
  comments.value = []
  history.value = []
  commentText.value = ''
  try {
    const data = await taskApi.detail(props.taskId)
    task.value = data
    if (!props.projectMembers || !props.projectMembers.length) {
      try {
        internalMembers.value = (await projectApi.members(data.projectId)) || []
      } catch (e) {
        internalMembers.value = []
      }
    }
    await Promise.all([loadComments(), loadHistory()])
  } catch (e) {

  }
}

async function loadComments() {
  comments.value = (await taskApi.comments(props.taskId)) || []
}

async function loadHistory() {
  history.value = (await taskApi.history(props.taskId)) || []
}

async function changeStatus(status) {
  if (!task.value || status === task.value.status) return
  statusSaving.value = true
  try {
    task.value = await taskApi.updateStatus(task.value.id, status)
    await loadHistory()
    ElMessage.success('状态已更新为' + (TASK_STATUS[status] ? TASK_STATUS[status].label : status))
    emit('changed')
  } finally {
    statusSaving.value = false
  }
}

async function changeAssignee(assigneeId) {
  if (!task.value) return
  assignSaving.value = true
  try {
    task.value = await taskApi.assign(task.value.id, assigneeId || null)
    await loadHistory()
    ElMessage.success('负责人已更新')
    emit('changed')
  } finally {
    assignSaving.value = false
  }
}

async function submitComment() {
  if (!commentText.value.trim()) {
    ElMessage.warning('评论内容不能为空')
    return
  }
  commentSaving.value = true
  try {
    comments.value = await taskApi.addComment(props.taskId, commentText.value.trim())
    commentText.value = ''
    await loadHistory()
    emit('changed')
  } finally {
    commentSaving.value = false
  }
}

async function removeComment(comment) {
  await ElMessageBox.confirm('确定删除这条评论吗？', '提示', { type: 'warning' })
  comments.value = await taskApi.deleteComment(props.taskId, comment.id)
  await loadHistory()
  ElMessage.success('评论已删除')
}

async function removeTask() {
  await ElMessageBox.confirm('删除后任务将从看板和列表中消失，确定继续吗？', '删除任务', {
    type: 'warning',
    confirmButtonText: '删除',
    confirmButtonClass: 'el-button--danger'
  })
  await taskApi.remove(props.taskId)
  ElMessage.success('任务已删除')
  emit('changed')
  emit('update:modelValue', false)
}

function historyType(action) {
  if (action === 'CREATE') return 'primary'
  if (action === 'STATUS') return 'success'
  if (action === 'ASSIGN') return 'warning'
  if (action === 'DELETE') return 'danger'
  if (action === 'COMMENT') return 'info'
  return ''
}

function historyValue(fieldName, value) {
  if (value === null || value === undefined || value === '' || value === 'null') return '空'
  if (fieldName === '优先级') return PRIORITY[value] ? PRIORITY[value].label : value
  if (fieldName === '截止时间') return fmtDateTime(value)
  if (fieldName === '负责人') {
    const member = assignableMembers.value.find((m) => String(m.userId) === String(value))
    return member ? (member.realName || member.username) : value
  }
  return value
}

function historyText(item) {
  if (item.action === 'UPDATE') {
    const oldValue = historyValue(item.fieldName, item.oldValue)
    const newValue = historyValue(item.fieldName, item.newValue)
    return (item.fieldName || '字段') + ' 由「' + oldValue + '」改为「' + newValue + '」'
  }
  if (item.action === 'STATUS') {
    const oldLabel = TASK_STATUS[item.oldValue] ? TASK_STATUS[item.oldValue].label : item.oldValue
    const newLabel = TASK_STATUS[item.newValue] ? TASK_STATUS[item.newValue].label : item.newValue
    return '任务状态由「' + oldLabel + '」变为「' + newLabel + '」'
  }
  if (item.action === 'COMMENT') {
    return '评论：' + (item.remark || '')
  }
  return ACTION_LABEL[item.action] || item.remark || '操作'
}
</script>

<style scoped>
.drawer-body { height: 100%; display: flex; flex-direction: column; }
.drawer-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 22px;
  border-bottom: 1px solid var(--border);
}
.drawer-scroll { flex: 1; overflow-y: auto; padding: 18px 24px 8px; }
.drawer-title { margin: 10px 0 6px; font-size: 21px; line-height: 1.45; }
.drawer-sub { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; color: var(--muted); font-size: 12px; }
.drawer-sub .dot { width: 4px; height: 4px; border-radius: 50%; background: #c7d0e2; }
.status-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin: 18px 0 4px;
  padding: 12px 14px;
  background: #f7f9fe;
  border: 1px solid var(--border);
  border-radius: 10px;
}
.status-label { font-size: 12.5px; color: var(--muted); }
.drawer-section { padding: 16px 0; border-bottom: 1px dashed var(--border); }
.drawer-section:last-child { border-bottom: none; }
.drawer-section h3 { margin: 0 0 12px; font-size: 14px; font-weight: 650; }
.count-pill {
  background: #eef2ff;
  color: var(--brand);
  border-radius: 20px;
  font-size: 11px;
  padding: 1px 8px;
  margin-left: 4px;
}
.comment-avatar { background: var(--brand); flex: 0 0 30px; font-size: 12px; }
.comment-del { margin-left: auto; color: var(--danger); cursor: pointer; font-size: 11.5px; }
.comment-del:hover { text-decoration: underline; }
.comment-form { margin-top: 10px; display: flex; flex-direction: column; gap: 8px; align-items: flex-end; }
.comment-form .el-textarea { width: 100%; }
.history-timeline { padding-left: 2px; }
.history-item .h-text { font-size: 12.5px; line-height: 1.7; color: var(--ink-2); }
.history-item .h-text strong { margin-right: 5px; color: var(--ink); }
.drawer-foot {
  display: flex;
  gap: 8px;
  padding: 14px 22px;
  border-top: 1px solid var(--border);
  background: #fff;
}
.drawer-loading { padding: 24px; }
</style>
