<template>
  <div class="page">
    <div class="dash-hero">
      <div>
        <div class="dash-hello">{{ greeting }}，{{ auth.displayName }}</div>
        <p class="page-sub">{{ today }} · 今天也把团队的事往前推一点</p>
      </div>
      <div class="dash-actions">
        <el-button @click="router.push('/my-tasks')">
          <el-icon><Tickets /></el-icon><span style="margin-left: 4px">我的任务</span>
        </el-button>
        <el-button type="primary" @click="router.push('/projects')">
          <el-icon><FolderOpened /></el-icon><span style="margin-left: 4px">进入项目</span>
        </el-button>
      </div>
    </div>

    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-icon"><el-icon><List /></el-icon></div>
        <div class="stat-value">{{ stats.total }}</div>
        <div class="stat-label">我负责的任务</div>
      </div>
      <div class="stat-card">
        <div class="stat-icon"><el-icon><Clock /></el-icon></div>
        <div class="stat-value">{{ stats.todo }}</div>
        <div class="stat-label">待处理</div>
      </div>
      <div class="stat-card ok">
        <div class="stat-icon"><el-icon><CircleCheck /></el-icon></div>
        <div class="stat-value">{{ stats.done }}<em>/ {{ stats.total }}</em></div>
        <div class="stat-label">已完成 · 完成率 {{ percent(stats.rate) }}%</div>
      </div>
      <div class="stat-card danger">
        <div class="stat-icon"><el-icon><WarningFilled /></el-icon></div>
        <div class="stat-value">{{ stats.overdue }}<em>逾期</em></div>
        <div class="stat-label">另有 {{ stats.dueSoon }} 项即将到期</div>
      </div>
    </div>

    <div class="dash-grid">
      <section class="card">
        <div class="card-head">
          <h3>我的任务状态分布</h3>
          <div class="grow"></div>
          <span class="muted small">共 {{ stats.total }} 项</span>
        </div>
        <div class="card-pad">
          <BaseChart v-if="stats.total" :option="statusOption" height="250px" />
          <el-empty v-else description="还没有任务，去项目里认领一个吧" :image-size="80" />
        </div>
      </section>

      <section class="card">
        <div class="card-head">
          <h3>最近到期</h3>
          <div class="grow"></div>
          <el-link type="primary" :underline="false" @click="router.push('/my-tasks')">全部任务</el-link>
        </div>
        <div v-if="dueTasks.length" class="due-list">
          <div v-for="task in dueTasks" :key="task.id" class="due-item" @click="openTask(task)">
            <div class="due-main">
              <div class="due-name">{{ task.taskName }}</div>
              <div class="due-sub">{{ task.projectName }} · {{ task.status === 'DOING' ? '进行中' : '待处理' }}</div>
            </div>
            <div class="due-right">
              <el-tag :type="task.overdue ? 'danger' : 'warning'" effect="light" size="small">
                {{ task.overdue ? '已逾期' : '临期' }}
              </el-tag>
              <span class="due-time">{{ fmtDateTime(task.dueDate) }}</span>
            </div>
          </div>
        </div>
        <div v-else class="empty-box">
          <el-icon><Sunny /></el-icon>
          <p>暂无临近截止的任务，节奏不错</p>
        </div>
      </section>
    </div>

    <div class="dash-grid">
      <section class="card">
        <div class="card-head">
          <h3>我的团队</h3>
          <div class="grow"></div>
          <el-link type="primary" :underline="false" @click="router.push('/teams')">管理团队</el-link>
        </div>
        <div v-if="teams.length" class="team-list">
          <div v-for="team in teams" :key="team.id" class="team-row" @click="router.push('/teams/' + team.id)">
            <div class="team-badge">{{ (team.teamName || 'T').slice(0, 1) }}</div>
            <div class="team-main">
              <strong>{{ team.teamName }}</strong>
              <span>{{ team.memberCount }} 名成员 · {{ team.myRole === 'OWNER' ? '我是负责人' : '我是成员' }}</span>
            </div>
            <el-icon class="muted"><ArrowRight /></el-icon>
          </div>
        </div>
        <div v-else class="empty-box">
          <el-icon><User /></el-icon>
          <p>还没有加入团队</p>
          <el-button type="primary" size="small" @click="router.push('/teams')">去创建或加入</el-button>
        </div>
      </section>

      <section class="card">
        <div class="card-head">
          <h3>我的预警</h3>
          <div class="grow"></div>
          <el-link type="primary" :underline="false" @click="router.push('/warnings')">预警中心</el-link>
        </div>
        <div v-if="warnings.length" class="warn-list">
          <div v-for="item in warnings.slice(0, 5)" :key="item.taskId" class="warn-item">
            <el-tag :type="item.warningType === 'OVERDUE' ? 'danger' : 'warning'" size="small" effect="dark">
              {{ item.warningType === 'OVERDUE' ? '逾期' : '临期' }}
            </el-tag>
            <div class="warn-main">
              <div class="warn-name">{{ item.taskName }}</div>
              <div class="warn-sub">{{ item.projectName }} · {{ remainText(item.remainHours) }}</div>
            </div>
            <el-icon class="muted" @click="openWarning(item)"><ArrowRight /></el-icon>
          </div>
        </div>
        <div v-else class="empty-box">
          <el-icon><BellFilled /></el-icon>
          <p>暂时没有逾期或临期任务</p>
        </div>
      </section>
    </div>

    <TaskDrawer
      v-model="drawerVisible"
      :task-id="activeTaskId"
      :can-manage-project="false"
      @changed="loadAll"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { warningApi, taskApi, teamApi } from '../api'
import { useAuthStore } from '../stores/auth'
import BaseChart from '../components/BaseChart.vue'
import TaskDrawer from '../components/TaskDrawer.vue'
import { TASK_STATUS, fmtDateTime, percent, remainText } from '../utils/format'

const router = useRouter()
const auth = useAuthStore()
const myTasks = ref([])
const teams = ref([])
const warnings = ref([])
const drawerVisible = ref(false)
const activeTaskId = ref(null)

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '夜深了'
  if (hour < 11) return '早上好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const today = computed(() => {
  const now = new Date()
  const weeks = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']
  return now.getFullYear() + ' 年 ' + (now.getMonth() + 1) + ' 月 ' + now.getDate() + ' 日 ' + weeks[now.getDay()]
})

const stats = computed(() => {
  const list = myTasks.value
  const todo = list.filter((t) => t.status === 'TODO').length
  const doing = list.filter((t) => t.status === 'DOING').length
  const done = list.filter((t) => t.status === 'DONE').length
  const overdue = list.filter((t) => t.overdue).length
  const dueSoon = list.filter((t) => !t.overdue && t.dueSoon).length
  return {
    total: list.length,
    todo,
    doing,
    done,
    overdue,
    dueSoon,
    rate: list.length ? (done * 100.0) / list.length : 0
  }
})

const statusOption = computed(() => {
  const data = [
    { name: '待处理', value: stats.value.todo, itemStyle: { color: TASK_STATUS.TODO.color } },
    { name: '进行中', value: stats.value.doing, itemStyle: { color: TASK_STATUS.DOING.color } },
    { name: '已完成', value: stats.value.done, itemStyle: { color: TASK_STATUS.DONE.color } }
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
        style: { text: String(stats.value.total), fontSize: 28, fontWeight: 700, fill: '#1f2a44', textAlign: 'center' }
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

const dueTasks = computed(() => {
  return myTasks.value
    .filter((t) => t.status !== 'DONE' && t.dueDate)
    .slice()
    .sort((a, b) => String(a.dueDate).localeCompare(String(b.dueDate)))
    .slice(0, 5)
})

async function loadAll() {
  try {
    const [tasks, teamList, warningList] = await Promise.all([taskApi.my(), teamApi.list(), warningApi.my()])
    myTasks.value = tasks || []
    teams.value = teamList || []
    warnings.value = warningList || []
  } catch (e) {

  }
}

function openTask(task) {
  activeTaskId.value = task.id
  drawerVisible.value = true
}

function openWarning(item) {
  activeTaskId.value = item.taskId
  drawerVisible.value = true
}

onMounted(loadAll)
</script>

<style scoped>
.dash-hero {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  background: linear-gradient(120deg, #ffffff 0%, #f2f6ff 100%);
  border: 1px solid var(--border);
  border-radius: 14px;
  padding: 22px 24px;
  box-shadow: var(--shadow);
  margin-bottom: 20px;
}
.dash-hero > div:first-child { flex: 1; min-width: 240px; }
.dash-hello { font-size: 22px; font-weight: 700; margin-bottom: 6px; }
.dash-actions { display: flex; gap: 8px; }
.dash-grid {
  display: grid;
  grid-template-columns: 1fr 1.15fr;
  gap: 16px;
  margin-bottom: 16px;
}
.due-list { padding: 6px 8px; }
.due-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  border-radius: 9px;
  cursor: pointer;
}
.due-item:hover { background: #f7f9fe; }
.due-main { flex: 1; min-width: 0; }
.due-name { font-size: 13px; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.due-sub { color: var(--muted); font-size: 11.5px; margin-top: 3px; }
.due-right { text-align: right; display: flex; flex-direction: column; align-items: flex-end; gap: 4px; }
.due-time { font-size: 11px; color: var(--muted); }
.team-list { padding: 6px 8px; }
.team-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 11px 14px;
  border-radius: 9px;
  cursor: pointer;
}
.team-row:hover { background: #f7f9fe; }
.team-badge {
  width: 36px; height: 36px; border-radius: 10px;
  background: var(--brand-soft); color: var(--brand);
  display: flex; align-items: center; justify-content: center;
  font-weight: 700; font-size: 15px;
}
.team-main { flex: 1; min-width: 0; }
.team-main strong { display: block; font-size: 13px; }
.team-main span { font-size: 11.5px; color: var(--muted); }
.warn-list { padding: 6px 8px; }
.warn-item { display: flex; align-items: center; gap: 10px; padding: 11px 14px; border-radius: 9px; }
.warn-item:hover { background: #f7f9fe; }
.warn-main { flex: 1; min-width: 0; }
.warn-name { font-size: 12.5px; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.warn-sub { font-size: 11.5px; color: var(--muted); margin-top: 3px; }
@media (max-width: 1000px) {
  .dash-grid { grid-template-columns: 1fr; }
}
</style>
