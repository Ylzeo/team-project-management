<template>
  <div class="page">
    <div class="page-head">
      <div class="grow">
        <h1 class="page-title">团队管理</h1>
      </div>
      <el-button @click="joinVisible = true">
        <el-icon><Connection /></el-icon><span style="margin-left: 4px">邀请码加入</span>
      </el-button>
      <el-button type="primary" @click="createVisible = true">
        <el-icon><Plus /></el-icon><span style="margin-left: 4px">创建团队</span>
      </el-button>
    </div>

    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-icon"><el-icon><User /></el-icon></div>
        <div class="stat-value">{{ teams.length }}</div>
        <div class="stat-label">加入的团队</div>
      </div>
      <div class="stat-card">
        <div class="stat-icon"><el-icon><Avatar /></el-icon></div>
        <div class="stat-value">{{ totalMembers }}</div>
        <div class="stat-label">团队成员合计</div>
      </div>
      <div class="stat-card ok">
        <div class="stat-icon"><el-icon><Star /></el-icon></div>
        <div class="stat-value">{{ ownerCount }}</div>
        <div class="stat-label">我负责的团队</div>
      </div>
    </div>

    <div v-if="teams.length" class="grid-cards">
      <div v-for="team in teams" :key="team.id" class="entity-card" @click="router.push('/teams/' + team.id)">
        <el-tag class="ec-badge" :type="team.myRole === 'OWNER' ? 'warning' : 'info'" effect="light" size="small">
          {{ team.myRole === 'OWNER' ? '负责人' : '成员' }}
        </el-tag>
        <div class="ec-top">
          <div class="entity-icon">{{ (team.teamName || 'T').slice(0, 1) }}</div>
          <div style="min-width: 0">
            <h3>{{ team.teamName }}</h3>
            <div class="muted small">{{ team.memberCount }} 名成员</div>
          </div>
        </div>
        <div class="desc">{{ team.description || '这个团队还没有填写简介' }}</div>
        <div class="ec-meta">
          <span>邀请码</span>
          <code class="invite-code">{{ team.inviteCode }}</code>
          <el-link type="primary" :underline="false" @click.stop="copyCode(team)">
            <el-icon><CopyDocument /></el-icon>
          </el-link>
          <div style="flex: 1"></div>
          <span>{{ fmtDate(team.createTime) }}</span>
        </div>
      </div>
    </div>

    <div v-else class="card empty-box">
      <el-icon><UserFilled /></el-icon>
      <p>还没有团队。创建一个团队，或用邀请码加入别人的团队。</p>
      <div class="flex-center gap-8" style="justify-content: center">
        <el-button type="primary" @click="createVisible = true">创建团队</el-button>
        <el-button @click="joinVisible = true">邀请码加入</el-button>
      </div>
    </div>

    <el-dialog v-model="createVisible" title="创建团队" width="480px" align-center @closed="resetCreate">
      <el-form ref="createRef" :model="createForm" :rules="createRules" label-position="top" @submit.prevent>
        <el-form-item label="团队名称" prop="teamName">
          <el-input v-model="createForm.teamName" maxlength="50" show-word-limit placeholder="例如：毕业设计小组" />
        </el-form-item>
        <el-form-item label="团队简介">
          <el-input v-model="createForm.description" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="说明团队目标与分工方式" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="createTeam">创建</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="joinVisible" title="凭邀请码加入团队" width="440px" align-center @closed="joinCode = ''">
      <p class="muted small" style="margin: 0 0 16px">
        向团队负责人索取 8 位邀请码，输入后即可加入。加入后可以查看团队项目并认领任务。
      </p>
      <el-input v-model="joinCode" placeholder="例如：WNA8DNSN" maxlength="8" size="large" style="letter-spacing: 4px; text-transform: uppercase" @keyup.enter="joinTeam" />
      <template #footer>
        <el-button @click="joinVisible = false">取消</el-button>
        <el-button type="primary" :loading="joining" @click="joinTeam">加入团队</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { teamApi } from '../api'
import { fmtDate } from '../utils/format'

const router = useRouter()
const teams = ref([])
const createVisible = ref(false)
const joinVisible = ref(false)
const creating = ref(false)
const joining = ref(false)
const joinCode = ref('')
const createRef = ref(null)
const createForm = reactive({ teamName: '', description: '' })

const createRules = {
  teamName: [{ required: true, message: '请填写团队名称', trigger: 'blur' }]
}

const totalMembers = computed(() => teams.value.reduce((sum, team) => sum + (team.memberCount || 0), 0))
const ownerCount = computed(() => teams.value.filter((team) => team.myRole === 'OWNER').length)

async function load() {
  teams.value = (await teamApi.list()) || []
}

function resetCreate() {
  createForm.teamName = ''
  createForm.description = ''
  if (createRef.value) createRef.value.resetFields()
}

async function createTeam() {
  if (!createRef.value) return
  const valid = await createRef.value.validate().catch(() => false)
  if (!valid) return
  creating.value = true
  try {
    const team = await teamApi.create({ teamName: createForm.teamName.trim(), description: createForm.description || null })
    ElMessage.success('团队创建成功，邀请码：' + team.inviteCode)
    createVisible.value = false
    await load()
  } finally {
    creating.value = false
  }
}

async function joinTeam() {
  const code = joinCode.value.trim().toUpperCase()
  if (code.length !== 8) {
    ElMessage.warning('请输入 8 位邀请码')
    return
  }
  joining.value = true
  try {
    const team = await teamApi.join({ inviteCode: code })
    ElMessage.success('已加入团队：' + team.teamName)
    joinVisible.value = false
    joinCode.value = ''
    await load()
  } finally {
    joining.value = false
  }
}

async function copyCode(team) {
  try {
    await navigator.clipboard.writeText(team.inviteCode)
    ElMessage.success('邀请码已复制：' + team.inviteCode)
  } catch (e) {
    ElMessage.info('邀请码：' + team.inviteCode)
  }
}

onMounted(load)
</script>

<style scoped>
.invite-code { color: var(--ink); font-size: 12.5px; letter-spacing: 1.5px; }
</style>
