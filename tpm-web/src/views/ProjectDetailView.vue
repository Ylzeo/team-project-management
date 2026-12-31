<template>
  <div class="page" v-loading="pageLoading">
    <template v-if="project">
      <div class="detail-hero">
        <div class="dh-top">
          <div style="flex: 1; min-width: 280px">
            <div class="flex-center gap-8" style="margin-bottom: 8px; flex-wrap: wrap">
              <el-button link @click="router.push('/projects')">
                <el-icon style="margin-right: 4px"><ArrowLeft /></el-icon>返回项目列表
              </el-button>
              <el-tag :type="projectStatusMeta.type" effect="light" size="small">{{ projectStatusMeta.label }}</el-tag>
              <el-tag v-if="canManage" type="warning" effect="plain" size="small">我负责此项目</el-tag>
            </div>
            <h2>{{ project.projectName }}</h2>
            <div class="dh-meta">
              <span>
                <el-icon><FolderOpened /></el-icon>
                <router-link :to="'/teams/' + project.teamId">{{ project.teamName || '未知团队' }}</router-link>
              </span>
              <span><el-icon><Avatar /></el-icon>负责人：{{ project.ownerName || '-' }}</span>
              <span><el-icon><Calendar /></el-icon>{{ dateRangeText }}</span>
              <span><el-icon><User /></el-icon>{{ project.memberCount || 0 }} 名成员</span>
              <span v-if="daysLeftText"><el-icon><Clock /></el-icon>{{ daysLeftText }}</span>
            </div>
          </div>
          <div v-if="canManage" class="dh-actions">
            <el-button @click="editVisible = true">
              <el-icon><Edit /></el-icon><span style="margin-left: 4px">编辑项目</span>
            </el-button>
            <el-dropdown trigger="click" @command="onStatusCommand">
              <el-button :disabled="statusSaving">
                状态流转<el-icon style="margin-left: 4px"><ArrowDown /></el-icon>
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item
                    v-for="action in statusActions"
                    :key="action.key"
                    :command="action.key"
                    :disabled="action.disabled"
                  >
                    {{ action.label }}
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
            <el-button type="danger" plain @click="removeProject">
              <el-icon><Delete /></el-icon><span style="margin-left: 4px">删除项目</span>
            </el-button>
          </div>
        </div>
        <p class="project-desc">{{ project.description || '这个项目还没有填写描述。' }}</p>
      </div>

      <div class="stat-grid">
        <div class="stat-card">
          <div class="stat-icon"><el-icon><List /></el-icon></div>
          <div class="stat-value">{{ stats.taskTotal || 0 }}</div>
          <div class="stat-label">任务总数</div>
        </div>
        <div class="stat-card warn">
          <div class="stat-icon"><el-icon><Clock /></el-icon></div>
          <div class="stat-value">{{ stats.todoCount || 0 }}</div>
          <div class="stat-label">待处理</div>
        </div>
        <div class="stat-card">
          <div class="stat-icon"><el-icon><Loading /></el-icon></div>
          <div class="stat-value">{{ stats.doingCount || 0 }}</div>
          <div class="stat-label">进行中</div>
        </div>
        <div class="stat-card ok">
          <div class="stat-icon"><el-icon><CircleCheck /></el-icon></div>
          <div class="stat-value">{{ stats.doneCount || 0 }}</div>
          <div class="stat-label">已完成</div>
        </div>
        <div class="stat-card danger">
          <div class="stat-icon"><el-icon><WarningFilled /></el-icon></div>
          <div class="stat-value">{{ stats.overdueCount || 0 }}</div>
          <div class="stat-label">已逾期</div>
        </div>
        <div class="stat-card ok">
          <div class="stat-icon"><el-icon><TrendCharts /></el-icon></div>
          <div class="stat-value">{{ percent(stats.completionRate) }}<em>%</em></div>
          <div class="stat-label">完成率</div>
        </div>
      </div>

      <el-tabs v-model="tab" class="project-tabs">
        <el-tab-pane name="board">
          <template #label>看板 <span class="tab-count">{{ stats.taskTotal || 0 }}</span></template>
          <div class="toolbar">
            <el-button type="primary" @click="openCreateTask">
              <el-icon><Plus /></el-icon><span style="margin-left: 4px">新建任务</span>
            </el-button>
            <el-button :loading="boardLoading" @click="loadBoard">
              <el-icon><Refresh /></el-icon><span style="margin-left: 4px">刷新看板</span>
            </el-button>
            <div class="grow"></div>
            <span class="muted small">点击卡片查看详情，用卡片底部的按钮推进状态</span>
          </div>
          <div class="board" v-loading="boardLoading">
            <div v-for="col in columns" :key="col.status" class="board-col">
              <div class="board-col-head">
                <span class="bar" :class="col.bar"></span>
                <span>{{ col.label }}</span>
                <span class="count">{{ columnTasks(col.status).length }}</span>
              </div>
              <div
                v-for="task in columnTasks(col.status)"
                :key="task.id"
                class="task-card"
                @click="openTask(task)"
              >
                <div class="tc-title">{{ task.taskName }}</div>
                <div class="tc-tags">
                  <el-tag :type="priorityMeta(task.priority).type" effect="light" size="small">
                    {{ priorityMeta(task.priority).label }}
                  </el-tag>
                  <el-tag v-if="task.overdue" type="danger" effect="light" size="small">已逾期</el-tag>
                  <el-tag v-else-if="task.dueSoon" type="warning" effect="light" size="small">即将到期</el-tag>
                </div>
                <div class="tc-foot">
                  <span class="due" :class="{ overdue: task.overdue, soon: task.dueSoon && !task.overdue }">
                    {{ task.dueDate ? fmtDateTime(task.dueDate) : '不限截止' }}
                  </span>
                  <span class="assignee">{{ task.assigneeName || '待认领' }}</span>
                </div>
                <div class="tc-ops" @click.stop>
                  <el-select
                    v-if="canManage"
                    class="assignee-select"
                    :model-value="task.assigneeId"
                    size="small"
                    clearable
                    placeholder="待认领"
                    :disabled="assigningId === task.id"
                    @change="(value) => changeTaskAssignee(task, value)"
                  >
                    <el-option
                      v-for="member in projectMembers"
                      :key="member.userId"
                      :label="member.realName || member.username"
                      :value="member.userId"
                    />
                  </el-select>
                  <el-button
                    size="small"
                    type="primary"
                    plain
                    :loading="advancingId === task.id"
                    :disabled="!canAdvance(task)"
                    @click="advanceTask(task)"
                  >
                    {{ advanceLabel(task.status) }}
                  </el-button>
                </div>
              </div>
              <div v-if="!columnTasks(col.status).length" class="col-empty">
                <el-icon><Finished /></el-icon>
                <span>暂无任务</span>
              </div>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane name="list" lazy>
          <template #label>任务列表 <span class="tab-count">{{ stats.taskTotal || 0 }}</span></template>
          <div class="card">
            <div class="card-head">
              <el-radio-group v-model="statusFilter" size="small">
                <el-radio-button value="">全部</el-radio-button>
                <el-radio-button value="TODO">待处理</el-radio-button>
                <el-radio-button value="DOING">进行中</el-radio-button>
                <el-radio-button value="DONE">已完成</el-radio-button>
                <el-radio-button value="OVERDUE">已逾期</el-radio-button>
              </el-radio-group>
              <div class="grow"></div>
              <el-button size="small" :loading="listLoading" @click="loadTaskList">
                <el-icon><Refresh /></el-icon><span style="margin-left: 4px">刷新</span>
              </el-button>
              <el-button type="primary" size="small" @click="openCreateTask">
                <el-icon><Plus /></el-icon><span style="margin-left: 4px">新建任务</span>
              </el-button>
            </div>
            <div v-loading="listLoading" class="table-wrap">
              <el-table v-if="filteredTasks.length" :data="filteredTasks" style="width: 100%" @row-click="openTask">
                <el-table-column label="任务名" min-width="240">
                  <template #default="{ row }">
                    <div class="task-title" :class="{ done: row.status === 'DONE' }">{{ row.taskName }}</div>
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
                <el-table-column label="负责人" width="110">
                  <template #default="{ row }">{{ row.assigneeName || '待认领' }}</template>
                </el-table-column>
                <el-table-column label="截止时间" width="170">
                  <template #default="{ row }">
                    <span :class="{ 'text-danger': row.overdue, 'text-warn': row.dueSoon && !row.overdue }">
                      {{ row.dueDate ? fmtDateTime(row.dueDate) : '未设置' }}
                    </span>
                  </template>
                </el-table-column>
                <el-table-column label="创建时间" width="160">
                  <template #default="{ row }">{{ fmtDateTime(row.createTime) }}</template>
                </el-table-column>
                <el-table-column label="操作" width="170" align="right">
                  <template #default="{ row }">
                    <div class="table-actions" style="justify-content: flex-end">
                      <el-button link type="primary" size="small" @click.stop="openTask(row)">详情</el-button>
                      <template v-if="canEditTask(row)">
                        <el-button link type="primary" size="small" @click.stop="openEditTask(row)">编辑</el-button>
                        <el-button link type="danger" size="small" @click.stop="removeTask(row)">删除</el-button>
                      </template>
                    </div>
                  </template>
                </el-table-column>
              </el-table>
              <div v-else class="empty-box">
                <el-icon><Finished /></el-icon>
                <p>{{ taskList.length ? '当前筛选下没有任务，换个状态试试' : '项目里还没有任务，先建一个吧' }}</p>
                <el-button type="primary" @click="openCreateTask">新建任务</el-button>
              </div>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane name="members" lazy>
          <template #label>成员 <span class="tab-count">{{ projectMembers.length }}</span></template>
          <div class="card">
            <div class="card-head">
              <h3>项目成员</h3>
              <div class="grow"></div>
              <el-button v-if="canManage" type="primary" size="small" @click="openAddMember">
                <el-icon><Plus /></el-icon><span style="margin-left: 4px">添加成员</span>
              </el-button>
            </div>
            <div v-loading="memberLoading" class="table-wrap">
              <el-table v-if="projectMembers.length" :data="projectMembers" style="width: 100%">
                <el-table-column label="姓名" min-width="180">
                  <template #default="{ row }">
                    <div class="flex-center gap-8">
                      <el-avatar :size="30" class="member-avatar">{{ initial(row.realName || row.username) }}</el-avatar>
                      <span style="font-weight: 600; font-size: 13px">{{ row.realName || row.username }}</span>
                    </div>
                  </template>
                </el-table-column>
                <el-table-column label="账号" min-width="140">
                  <template #default="{ row }">@{{ row.username }}</template>
                </el-table-column>
                <el-table-column label="项目角色" width="120">
                  <template #default="{ row }">
                    <el-tag :type="row.memberRole === 'MANAGER' ? 'primary' : 'info'" effect="light" size="small">
                      {{ row.memberRole === 'MANAGER' ? '负责人' : '成员' }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="加入时间" width="170">
                  <template #default="{ row }">{{ fmtDate(row.joinTime) }}</template>
                </el-table-column>
                <el-table-column v-if="canManage" label="操作" width="100" align="right">
                  <template #default="{ row }">
                    <el-button
                      v-if="row.userId !== project.ownerId"
                      link
                      type="danger"
                      size="small"
                      @click="removeMember(row)"
                    >移除</el-button>
                    <span v-else class="muted small">负责人</span>
                  </template>
                </el-table-column>
              </el-table>
              <div v-else class="empty-box">
                <el-icon><User /></el-icon>
                <p>项目还没有成员</p>
              </div>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane name="stats" lazy>
          <template #label>统计分析</template>
          <div v-loading="statsLoading">
            <div class="stat-grid">
              <div class="stat-card">
                <div class="stat-icon"><el-icon><List /></el-icon></div>
                <div class="stat-value">{{ stats.taskTotal || 0 }}</div>
                <div class="stat-label">任务总数</div>
              </div>
              <div class="stat-card ok">
                <div class="stat-icon"><el-icon><TrendCharts /></el-icon></div>
                <div class="stat-value">{{ percent(stats.completionRate) }}<em>%</em></div>
                <div class="stat-label">整体完成率</div>
              </div>
              <div class="stat-card danger">
                <div class="stat-icon"><el-icon><WarningFilled /></el-icon></div>
                <div class="stat-value">{{ stats.overdueCount || 0 }}</div>
                <div class="stat-label">已逾期</div>
              </div>
              <div class="stat-card warn">
                <div class="stat-icon"><el-icon><Clock /></el-icon></div>
                <div class="stat-value">{{ stats.dueSoonCount || 0 }}</div>
                <div class="stat-label">临期任务</div>
              </div>
            </div>

            <div class="stats-layout">
              <section class="card">
                <div class="card-head">
                  <h3>任务状态占比</h3>
                  <div class="grow"></div>
                  <span class="muted small">共 {{ stats.taskTotal || 0 }} 项</span>
                </div>
                <div class="card-pad">
                  <BaseChart v-if="stats.taskTotal" :option="statusOption" height="260px" />
                  <div v-else class="empty-box">
                    <el-icon><Finished /></el-icon>
                    <p>还没有任务，暂无统计数据</p>
                  </div>
                </div>
              </section>

              <section class="card">
                <div class="card-head">
                  <h3>成员任务负载</h3>
                  <div class="grow"></div>
                  <span class="muted small">{{ memberLoad.length }} 名成员</span>
                </div>
                <el-table v-if="memberLoad.length" :data="memberLoad" style="width: 100%" size="small">
                  <el-table-column label="成员" min-width="110">
                    <template #default="{ row }">{{ row.realName || '成员 ' + row.userId }}</template>
                  </el-table-column>
                  <el-table-column label="任务" width="66" align="center" prop="totalCount" />
                  <el-table-column label="待处理" width="76" align="center" prop="todoCount" />
                  <el-table-column label="进行中" width="76" align="center" prop="doingCount" />
                  <el-table-column label="已完成" width="76" align="center" prop="doneCount" />
                  <el-table-column label="逾期" width="66" align="center">
                    <template #default="{ row }">
                      <span :class="{ 'text-danger': row.overdueCount > 0 }">{{ row.overdueCount || 0 }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column label="完成率" min-width="150">
                    <template #default="{ row }">
                      <el-progress
                        :percentage="progressValue(row.completionRate)"
                        :stroke-width="8"
                        :color="progressColor(row)"
                        :format="() => percent(row.completionRate) + '%'"
                      />
                    </template>
                  </el-table-column>
                </el-table>
                <div v-else class="empty-box">
                  <el-icon><User /></el-icon>
                  <p>暂无成员负载数据</p>
                </div>
              </section>
            </div>

            <section class="card mt-16">
              <div class="card-head">
                <h3>逾期与临期预警</h3>
                <div class="grow"></div>
                <el-tag v-if="warnings.length" type="danger" effect="light" size="small">{{ warnings.length }} 条</el-tag>
              </div>
              <el-table v-if="warnings.length" :data="warnings" style="width: 100%" @row-click="openWarning">
                <el-table-column label="任务" min-width="220">
                  <template #default="{ row }">
                    <div class="warn-name">{{ row.taskName }}</div>
                    <div class="muted small">{{ row.projectName }}</div>
                  </template>
                </el-table-column>
                <el-table-column label="负责人" width="110">
                  <template #default="{ row }">{{ row.assigneeName || '待认领' }}</template>
                </el-table-column>
                <el-table-column label="优先级" width="90">
                  <template #default="{ row }">
                    <el-tag :type="priorityMeta(row.priority).type" effect="light" size="small">
                      {{ priorityMeta(row.priority).short }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="截止时间" width="170">
                  <template #default="{ row }">{{ fmtDateTime(row.dueDate) }}</template>
                </el-table-column>
                <el-table-column label="预警" width="200">
                  <template #default="{ row }">
                    <el-tag :type="row.warningType === 'OVERDUE' ? 'danger' : 'warning'" effect="dark" size="small">
                      {{ row.warningType === 'OVERDUE' ? '已逾期' : '即将到期' }}
                    </el-tag>
                    <span class="muted small" style="margin-left: 6px">{{ remainText(row.remainHours) }}</span>
                  </template>
                </el-table-column>
              </el-table>
              <div v-else class="empty-box">
                <el-icon><CircleCheck /></el-icon>
                <p>项目暂无逾期或临期任务</p>
              </div>
            </section>
          </div>
        </el-tab-pane>
      </el-tabs>

      <ProjectFormDialog
        v-model="editVisible"
        :teams="[]"
        :team-id="project.teamId"
        :project="project"
        @saved="onProjectSaved"
      />

      <TaskFormDialog
        v-model="taskFormVisible"
        :project-id="projectId"
        :members="projectMembers"
        :task="editingTask"
        :can-manage-project="canManage"
        @saved="onTaskSaved"
      />

      <TaskDrawer
        v-model="drawerVisible"
        :task-id="activeTaskId"
        :project-members="projectMembers"
        :can-manage-project="canManage"
        @changed="refreshAfterTaskChange"
        @edit="openEditTask"
      />

      <el-dialog v-model="addMemberVisible" title="添加项目成员" width="460px" align-center>
        <p class="muted small" style="margin: 0 0 14px">
          只能从项目所属团队中选择成员。已在项目里的成员不会出现在下面。
        </p>
        <el-select v-model="addMemberId" filterable placeholder="选择团队成员" class="w-full" :loading="teamLoading">
          <el-option
            v-for="member in memberCandidates"
            :key="member.userId"
            :label="(member.realName || member.username) + '（@' + member.username + '）'"
            :value="member.userId"
          />
        </el-select>
        <div v-if="!memberCandidates.length" class="muted small" style="margin-top: 10px">
          团队成员都已加入本项目，或团队里还没有其他成员。
        </div>
        <template #footer>
          <el-button @click="addMemberVisible = false">取消</el-button>
          <el-button type="primary" :disabled="!addMemberId" :loading="addingMember" @click="confirmAddMember">添加</el-button>
        </template>
      </el-dialog>
    </template>

    <div v-else-if="!pageLoading" class="card empty-box">
      <el-icon><FolderOpened /></el-icon>
      <p>项目不存在，可能已被删除，或你没有访问权限。</p>
      <el-button type="primary" @click="router.push('/projects')">返回项目列表</el-button>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { projectApi, statsApi, taskApi, teamApi, warningApi } from '../api'
import { useAuthStore } from '../stores/auth'
import { PRIORITY, PROJECT_STATUS, TASK_STATUS, fmtDate, fmtDateTime, percent, remainText } from '../utils/format'
import BaseChart from '../components/BaseChart.vue'
import ProjectFormDialog from '../components/ProjectFormDialog.vue'
import TaskDrawer from '../components/TaskDrawer.vue'
import TaskFormDialog from '../components/TaskFormDialog.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const projectId = computed(() => route.params.id)
const meId = computed(() => (auth.user ? auth.user.id : null))

const project = ref(null)
const stats = ref({})
const projectMembers = ref([])
const board = ref({ TODO: [], DOING: [], DONE: [] })
const taskList = ref([])
const memberLoad = ref([])
const warnings = ref([])

const tab = ref('board')
const statusFilter = ref('')
const loaded = reactive({ board: false, list: false, members: false, stats: false })
const pageLoading = ref(true)
const boardLoading = ref(false)
const listLoading = ref(false)
const memberLoading = ref(false)
const statsLoading = ref(false)

const editVisible = ref(false)
const taskFormVisible = ref(false)
const editingTask = ref(null)
const drawerVisible = ref(false)
const activeTaskId = ref(null)
const advancingId = ref(null)
const assigningId = ref(null)
const statusSaving = ref(false)

const addMemberVisible = ref(false)
const addMemberId = ref(null)
const addingMember = ref(false)
const teamLoading = ref(false)
const teamMembers = ref([])

const columns = [
  { status: 'TODO', label: '待处理', bar: 'todo' },
  { status: 'DOING', label: '进行中', bar: 'doing' },
  { status: 'DONE', label: '已完成', bar: 'done' }
]

const ADVANCE_MAP = {
  TODO: { status: 'DOING', label: '开始处理' },
  DOING: { status: 'DONE', label: '标记完成' },
  DONE: { status: 'TODO', label: '重新打开' }
}

const canManage = computed(() => !!(project.value && project.value.myRole === 'MANAGER'))

const projectStatusMeta = computed(() => {
  const status = project.value ? project.value.status : ''
  return PROJECT_STATUS[status] || { label: status || '-', type: 'info' }
})

const daysLeftText = computed(() => {
  const days = stats.value.daysLeft
  if (days === null || days === undefined) return ''
  return days >= 0 ? '剩余 ' + days + ' 天' : '已超期 ' + Math.abs(days) + ' 天'
})

const dateRangeText = computed(() => {
  const start = project.value && project.value.startDate ? fmtDate(project.value.startDate) : '未设置'
  const end = project.value && project.value.endDate ? fmtDate(project.value.endDate) : '未设置'
  return start + ' ~ ' + end
})

const filteredTasks = computed(() => {
  if (!statusFilter.value) return taskList.value
  if (statusFilter.value === 'OVERDUE') return taskList.value.filter((task) => task.overdue)
  return taskList.value.filter((task) => task.status === statusFilter.value)
})

const memberCandidates = computed(() => {
  const exists = new Set(projectMembers.value.map((member) => member.userId))
  return teamMembers.value.filter((member) => !exists.has(member.userId))
})

const statusActions = computed(() => {
  const status = project.value ? project.value.status : ''
  return [
    { key: 'start', status: 'IN_PROGRESS', label: '开始项目', disabled: status !== 'PLANNING' },
    { key: 'finish', status: 'FINISHED', label: '标记完成', disabled: status !== 'IN_PROGRESS' },
    { key: 'archive', status: 'ARCHIVED', label: '归档项目', disabled: status === 'ARCHIVED' },
    {
      key: 'reactivate',
      status: 'IN_PROGRESS',
      label: '重新激活',
      disabled: status !== 'FINISHED' && status !== 'ARCHIVED'
    }
  ]
})

const statusOption = computed(() => {
  const total = Number(stats.value.taskTotal || 0)
  const data = [
    { name: '待处理', value: Number(stats.value.todoCount || 0), itemStyle: { color: TASK_STATUS.TODO.color } },
    { name: '进行中', value: Number(stats.value.doingCount || 0), itemStyle: { color: TASK_STATUS.DOING.color } },
    { name: '已完成', value: Number(stats.value.doneCount || 0), itemStyle: { color: TASK_STATUS.DONE.color } }
  ]
  return {
    tooltip: { trigger: 'item', formatter: '{b}：{c} 项（{d}%）' },
    legend: { bottom: 0, icon: 'circle', itemWidth: 8, itemHeight: 8 },
    series: [
      {
        type: 'pie',
        radius: ['56%', '76%'],
        center: ['50%', '43%'],
        itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 6 },
        label: { show: false },
        emphasis: { scaleSize: 6 },
        data
      }
    ],
    graphic: [
      {
        type: 'text',
        left: 'center',
        top: '34%',
        style: { text: String(total), fontSize: 28, fontWeight: 700, fill: '#1f2a44', textAlign: 'center' }
      },
      {
        type: 'text',
        left: 'center',
        top: '49%',
        style: { text: '总任务', fontSize: 12, fill: '#7c8aa5', textAlign: 'center' }
      }
    ]
  }
})

function statusMeta(status) {
  return TASK_STATUS[status] || { label: status || '-', type: 'info' }
}

function priorityMeta(priority) {
  return PRIORITY[priority] || { label: priority || '-', short: priority || '-', type: 'info' }
}

function initial(name) {
  return (name || '?').slice(0, 1).toUpperCase()
}

function columnTasks(status) {
  return board.value[status] || []
}

function advanceLabel(status) {
  const action = ADVANCE_MAP[status]
  return action ? action.label : '推进'
}

function progressValue(rate) {
  return Math.min(100, Math.max(0, Number(rate || 0)))
}

function progressColor(row) {
  if (row.overdueCount > 0) return '#e5484d'
  if (progressValue(row.completionRate) >= 100) return '#18a058'
  return '#4f6ef7'
}

function canEditTask(task) {
  return canManage.value || task.creatorId === meId.value
}

function canAdvance(task) {
  return canManage.value || task.assigneeId === meId.value || task.creatorId === meId.value
}

async function loadProject(showLoading = true) {
  if (showLoading) pageLoading.value = true
  try {
    project.value = await projectApi.detail(projectId.value)
  } catch (e) {

    if (showLoading) project.value = null
  } finally {
    if (showLoading) pageLoading.value = false
  }
}

async function loadStatsBar() {
  try {
    stats.value = (await statsApi.project(projectId.value)) || {}
  } catch (e) {

  }
}

async function loadMembers() {
  memberLoading.value = true
  try {
    projectMembers.value = (await projectApi.members(projectId.value)) || []
    loaded.members = true
  } catch (e) {

  } finally {
    memberLoading.value = false
  }
}

async function loadBoard() {
  boardLoading.value = true
  try {
    const data = await taskApi.board(projectId.value)
    board.value = Object.assign({ TODO: [], DOING: [], DONE: [] }, data || {})
    loaded.board = true
  } catch (e) {

  } finally {
    boardLoading.value = false
  }
}

async function loadTaskList() {
  listLoading.value = true
  try {
    taskList.value = (await taskApi.list(projectId.value)) || []
    loaded.list = true
  } catch (e) {

  } finally {
    listLoading.value = false
  }
}

async function loadStatsTab() {
  statsLoading.value = true
  try {
    const [loads, warningList] = await Promise.all([
      statsApi.memberLoad(projectId.value),
      warningApi.project(projectId.value)
    ])
    memberLoad.value = loads || []
    warnings.value = warningList || []
    loaded.stats = true
  } catch (e) {

  } finally {
    statsLoading.value = false
  }
}

async function refreshAfterTaskChange() {
  await Promise.all([loadBoard(), loadStatsBar(), loadStatsTab()])
  if (loaded.list) await loadTaskList()
}

async function refreshAfterMemberChange() {
  await Promise.all([loadProject(false), loadStatsBar(), loadMembers()])
  if (loaded.stats) await loadStatsTab()
}

function openTask(task) {
  activeTaskId.value = task.id
  drawerVisible.value = true
}

function openWarning(row) {
  activeTaskId.value = row.taskId
  drawerVisible.value = true
}

function openCreateTask() {
  editingTask.value = null
  taskFormVisible.value = true
}

function openEditTask(task) {
  drawerVisible.value = false
  editingTask.value = task
  taskFormVisible.value = true
}

async function onTaskSaved() {
  taskFormVisible.value = false
  editingTask.value = null
  await refreshAfterTaskChange()
}

async function advanceTask(task) {
  const action = ADVANCE_MAP[task.status]
  if (!action) return
  advancingId.value = task.id
  try {
    await taskApi.updateStatus(task.id, action.status)
    ElMessage.success('任务已更新为「' + statusMeta(action.status).label + '」')
    await refreshAfterTaskChange()
  } finally {
    advancingId.value = null
  }
}

async function changeTaskAssignee(task, assigneeId) {
  if ((task.assigneeId || null) === (assigneeId || null)) return
  assigningId.value = task.id
  try {
    await taskApi.assign(task.id, assigneeId || null)
    ElMessage.success('负责人已更新')
    await refreshAfterTaskChange()
  } finally {
    assigningId.value = null
  }
}

async function removeTask(row) {
  try {
    await ElMessageBox.confirm('删除后任务会从看板、列表与统计中移除，确定删除「' + row.taskName + '」吗？', '删除任务', {
      type: 'warning',
      confirmButtonText: '删除',
      confirmButtonClass: 'el-button--danger'
    })
  } catch (e) {
    return
  }
  await taskApi.remove(row.id)
  ElMessage.success('任务已删除')
  await refreshAfterTaskChange()
}

async function onProjectSaved(saved) {
  if (saved) {
    project.value = saved
  } else {
    await loadProject(false)
  }
  await loadStatsBar()
}

async function onStatusCommand(key) {
  const action = statusActions.value.find((item) => item.key === key)
  if (!action || action.disabled) return
  statusSaving.value = true
  try {
    project.value = await projectApi.updateStatus(projectId.value, action.status)
    ElMessage.success('项目状态已更新为「' + projectStatusMeta.value.label + '」')
    await loadStatsBar()
  } finally {
    statusSaving.value = false
  }
}

async function removeProject() {
  try {
    await ElMessageBox.confirm(
      '删除后项目下的任务、评论与统计数据会一并删除，且无法恢复。确定删除「' + project.value.projectName + '」吗？',
      '删除项目',
      { type: 'warning', confirmButtonText: '删除', confirmButtonClass: 'el-button--danger' }
    )
  } catch (e) {
    return
  }
  await projectApi.remove(projectId.value)
  ElMessage.success('项目已删除')
  router.replace('/projects')
}

async function openAddMember() {
  addMemberId.value = null
  addMemberVisible.value = true
  if (teamMembers.value.length || !project.value) return
  teamLoading.value = true
  try {
    teamMembers.value = (await teamApi.members(project.value.teamId)) || []
  } catch (e) {

  } finally {
    teamLoading.value = false
  }
}

async function confirmAddMember() {
  if (!addMemberId.value) return
  addingMember.value = true
  try {
    await projectApi.addMember(projectId.value, addMemberId.value)
    ElMessage.success('成员已加入项目')
    addMemberVisible.value = false
    addMemberId.value = null
    await refreshAfterMemberChange()
  } finally {
    addingMember.value = false
  }
}

async function removeMember(row) {
  const name = row.realName || row.username
  try {
    await ElMessageBox.confirm('确定将「' + name + '」移出项目吗？移出后 TA 将无法查看本项目的任务。', '移除成员', {
      type: 'warning',
      confirmButtonText: '移除'
    })
  } catch (e) {
    return
  }
  await projectApi.removeMember(projectId.value, row.userId)
  ElMessage.success('已移除成员：' + name)
  await refreshAfterMemberChange()
}

async function loadTab(name) {
  if (!project.value) return
  if (name === 'list' && !loaded.list) await loadTaskList()
  if (name === 'members' && !loaded.members) await loadMembers()
  if (name === 'stats' && !loaded.stats) await loadStatsTab()
}

async function init() {
  board.value = { TODO: [], DOING: [], DONE: [] }
  taskList.value = []
  projectMembers.value = []
  memberLoad.value = []
  warnings.value = []
  stats.value = {}
  statusFilter.value = ''
  loaded.board = false
  loaded.list = false
  loaded.members = false
  loaded.stats = false
  await loadProject()
  if (!project.value) return
  await Promise.all([loadStatsBar(), loadMembers(), loadBoard(), loadStatsTab()])
  if (tab.value === 'list') await loadTaskList()
}

watch(tab, (name) => {
  loadTab(name)
})

watch(
  () => route.params.id,
  (value, oldValue) => {
    if (value && value !== oldValue) init()
  }
)

onMounted(init)
</script>

<style scoped>
.page { min-height: 60vh; }
.project-desc {
  margin: 14px 0 0;
  padding-top: 14px;
  border-top: 1px dashed var(--border);
  color: var(--muted);
  font-size: 13px;
  line-height: 1.8;
  white-space: pre-wrap;
}
.project-tabs :deep(.el-tabs__header) { margin-bottom: 16px; }
.tab-count {
  display: inline-block;
  background: #eef2ff;
  color: var(--brand);
  border-radius: 20px;
  font-size: 11px;
  padding: 0 7px;
  margin-left: 3px;
}
.col-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 26px 10px;
  color: var(--muted);
  font-size: 12px;
}
.col-empty .el-icon { font-size: 22px; color: #c3ccdd; }
.tc-ops {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed var(--border);
}
.tc-ops .assignee-select { flex: 1; min-width: 0; }
.task-card .assignee {
  max-width: 52%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.task-title { font-weight: 600; font-size: 13px; }
.task-title.done { text-decoration: line-through; color: var(--muted); }
.member-avatar { background: var(--brand); font-size: 12px; }
.table-wrap { min-height: 180px; }
.stats-layout {
  display: grid;
  grid-template-columns: 380px minmax(0, 1fr);
  gap: 16px;
  align-items: start;
}
.warn-name { font-weight: 600; font-size: 13px; }
@media (max-width: 1100px) {
  .stats-layout { grid-template-columns: 1fr; }
}
</style>
