<template>
  <div class="page">
    <div class="page-head">
      <div class="grow">
        <h1 class="page-title">项目管理</h1>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon><span style="margin-left: 4px">新建项目</span>
      </el-button>
    </div>

    <div v-loading="loading" element-loading-text="正在加载项目…" class="project-body">
      <div class="stat-grid">
        <div class="stat-card">
          <div class="stat-icon"><el-icon><FolderOpened /></el-icon></div>
          <div class="stat-value">{{ projects.length }}</div>
          <div class="stat-label">项目总数</div>
        </div>
        <div class="stat-card">
          <div class="stat-icon"><el-icon><Loading /></el-icon></div>
          <div class="stat-value">{{ countBy('IN_PROGRESS') }}</div>
          <div class="stat-label">进行中</div>
        </div>
        <div class="stat-card ok">
          <div class="stat-icon"><el-icon><CircleCheck /></el-icon></div>
          <div class="stat-value">{{ countBy('FINISHED') }}</div>
          <div class="stat-label">已完成</div>
        </div>
        <div class="stat-card warn">
          <div class="stat-icon"><el-icon><Star /></el-icon></div>
          <div class="stat-value">{{ managerCount }}</div>
          <div class="stat-label">我负责的</div>
        </div>
      </div>

      <div class="toolbar">
        <el-select v-model="teamFilter" placeholder="全部团队" clearable style="width: 180px">
          <el-option v-for="team in teams" :key="team.id" :label="team.teamName" :value="team.id" />
        </el-select>
        <el-radio-group v-model="statusFilter" size="small">
          <el-radio-button value="">全部</el-radio-button>
          <el-radio-button v-for="item in PROJECT_STATUS_OPTIONS" :key="item.value" :value="item.value">
            {{ item.label }}
          </el-radio-button>
        </el-radio-group>
        <el-input v-model="keyword" placeholder="搜索项目名称" clearable style="width: 220px">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <div class="grow"></div>
        <span class="muted small">共 {{ filtered.length }} 个</span>
      </div>

      <div v-if="filtered.length" class="grid-cards">
        <div v-for="project in filtered" :key="project.id" class="entity-card" @click="router.push('/projects/' + project.id)">
          <el-tag class="ec-badge" :type="project.myRole === 'MANAGER' ? 'warning' : 'info'" effect="light" size="small">
            {{ project.myRole === 'MANAGER' ? '负责人' : '成员' }}
          </el-tag>

          <div class="ec-status">
            <el-tag :type="statusMeta(project.status).type" effect="light" size="small">
              {{ statusMeta(project.status).label }}
            </el-tag>
          </div>

          <div class="ec-top">
            <div class="entity-icon"><el-icon><Folder /></el-icon></div>
            <div style="min-width: 0">
              <h3>{{ project.projectName }}</h3>
              <div class="muted small">{{ project.teamName || '未归属团队' }} · {{ project.memberCount || 0 }} 名成员</div>
            </div>
          </div>

          <div class="desc">{{ project.description || '这个项目还没有填写简介' }}</div>

          <div class="ec-meta">
            <span class="ec-dates">{{ fmtDate(project.startDate) }} ~ {{ fmtDate(project.endDate) }}</span>
            <div style="flex: 1"></div>
            <div v-if="project.myRole === 'MANAGER'" class="ec-more" @click.stop>
              <el-dropdown trigger="click" @command="(command) => onCommand(command, project)">
                <el-button link size="small">
                  更多<el-icon style="margin-left: 2px"><ArrowDown /></el-icon>
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="edit"><el-icon><Edit /></el-icon>编辑</el-dropdown-item>
                    <el-dropdown-item v-if="project.status !== 'ARCHIVED'" command="archive">
                      <el-icon><Box /></el-icon>归档
                    </el-dropdown-item>
                    <el-dropdown-item command="remove" divided><el-icon><Delete /></el-icon>删除</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </div>
        </div>
      </div>

      <div v-else-if="!loading && projects.length" class="card empty-box">
        <el-icon><Search /></el-icon>
        <p>没有符合条件的项目</p>
        <el-button @click="resetFilters">清空筛选</el-button>
      </div>

      <div v-else-if="!loading" class="card empty-box">
        <el-icon><FolderOpened /></el-icon>
        <p>还没有项目，先创建一个项目，或加入团队后参与项目。</p>
        <div class="flex-center gap-8" style="justify-content: center">
          <el-button type="primary" @click="openCreate">新建项目</el-button>
          <el-button @click="router.push('/teams')">去团队看看</el-button>
        </div>
      </div>
    </div>

    <ProjectFormDialog v-model="formVisible" :teams="teams" :project="editing" @saved="onSaved" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { projectApi, teamApi } from '../api'
import { PROJECT_STATUS, PROJECT_STATUS_OPTIONS, fmtDate } from '../utils/format'
import ProjectFormDialog from '../components/ProjectFormDialog.vue'

const router = useRouter()
const projects = ref([])
const teams = ref([])
const loading = ref(false)
const teamFilter = ref(null)
const statusFilter = ref('')
const keyword = ref('')
const formVisible = ref(false)
const editing = ref(null)

const managerCount = computed(() => projects.value.filter((project) => project.myRole === 'MANAGER').length)

const filtered = computed(() => {
  const text = keyword.value.trim().toLowerCase()
  return projects.value.filter((project) => {
    if (teamFilter.value && project.teamId !== teamFilter.value) return false
    if (statusFilter.value && project.status !== statusFilter.value) return false
    if (text && !(project.projectName || '').toLowerCase().includes(text)) return false
    return true
  })
})

function statusMeta(status) {
  return PROJECT_STATUS[status] || { label: status || '-', type: 'info' }
}

function countBy(status) {
  return projects.value.filter((project) => project.status === status).length
}

async function load() {
  loading.value = true
  try {
    const [projectList, teamList] = await Promise.all([projectApi.list(), teamApi.list()])
    projects.value = projectList || []
    teams.value = teamList || []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  if (!teams.value.length) {
    ElMessage.warning('请先创建或加入团队，再新建项目')
    return
  }
  editing.value = null
  formVisible.value = true
}

function openEdit(project) {
  editing.value = project
  formVisible.value = true
}

async function onSaved() {
  await load()
}

function resetFilters() {
  teamFilter.value = null
  statusFilter.value = ''
  keyword.value = ''
}

function onCommand(command, project) {
  if (command === 'edit') {
    openEdit(project)
  } else if (command === 'archive') {
    archiveProject(project)
  } else if (command === 'remove') {
    removeProject(project)
  }
}

async function archiveProject(project) {
  await projectApi.updateStatus(project.id, 'ARCHIVED')
  ElMessage.success('项目已归档')
  await load()
}

async function removeProject(project) {
  try {
    await ElMessageBox.confirm(
      '删除后项目下的任务会一并删除，且无法恢复。确定删除「' + project.projectName + '」吗？',
      '删除项目',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消', confirmButtonClass: 'el-button--danger' }
    )
  } catch (e) {
    return
  }
  await projectApi.remove(project.id)
  ElMessage.success('项目已删除')
  await load()
}

onMounted(load)
</script>

<style scoped>
.project-body { min-height: 260px; }
.ec-status { margin-bottom: 10px; }
.ec-dates { white-space: nowrap; }
</style>
