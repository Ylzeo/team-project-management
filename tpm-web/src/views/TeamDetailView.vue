<template>
  <div class="page" style="min-height: 320px" v-loading="loading">
    <template v-if="team">
      <div class="page-head">
        <div class="grow">
          <el-button link class="back-link" @click="router.push('/teams')">
            <el-icon><ArrowLeft /></el-icon>返回团队列表
          </el-button>
          <h1 class="page-title">{{ team.teamName }}</h1>
          <p class="page-sub">{{ team.description || '这个团队还没有填写简介。' }}</p>
        </div>
        <div class="flex-center gap-8" style="flex-wrap: wrap; padding-top: 28px">
          <el-tag :type="isOwner ? 'warning' : 'info'" effect="light" size="large">
            {{ isOwner ? '负责人' : '成员' }}
          </el-tag>
          <el-button v-if="isMember" type="danger" plain @click="leaveTeam">
            <el-icon><SwitchButton /></el-icon><span style="margin-left: 4px">退出团队</span>
          </el-button>
        </div>
      </div>

      <div class="stat-grid">
        <div class="stat-card">
          <div class="stat-icon"><el-icon><User /></el-icon></div>
          <div class="stat-value">{{ team.memberCount || 0 }}</div>
          <div class="stat-label">团队成员</div>
        </div>
        <div class="stat-card">
          <div class="stat-icon"><el-icon><FolderOpened /></el-icon></div>
          <div class="stat-value">{{ projects.length }}</div>
          <div class="stat-label">团队项目</div>
        </div>
        <div class="stat-card" :class="{ ok: isOwner }">
          <div class="stat-icon"><el-icon><Star /></el-icon></div>
          <div class="stat-value role-value">{{ isOwner ? '负责人' : '成员' }}</div>
          <div class="stat-label">我的角色</div>
        </div>
      </div>

      <div class="card mb-16">
        <div class="card-pad invite-row">
          <div class="invite-main">
            <div class="invite-label">团队邀请码</div>
            <div class="invite-code-lg mono">{{ team.inviteCode }}</div>
            <p class="muted small">把邀请码发给同学即可加入团队</p>
          </div>
          <el-button size="large" @click="copyCode">
            <el-icon><CopyDocument /></el-icon><span style="margin-left: 4px">复制邀请码</span>
          </el-button>
        </div>
      </div>

      <section v-if="isOwner" class="card mb-16">
        <div class="card-head">
          <h3>负责人操作</h3>
          <div class="grow"></div>
          <span class="muted small">负责人不能退出团队，如需离开请先转让负责人</span>
        </div>
        <div class="card-pad">
          <p class="muted small" style="margin: 0 0 14px; line-height: 1.8">
            作为负责人，你可以修改团队名称与简介、把负责人转让给其他成员，或解散团队。解散后团队下的项目与任务都会被删除，且不可恢复。
          </p>
          <div class="flex-center gap-8" style="flex-wrap: wrap">
            <el-button @click="openEdit">
              <el-icon><Edit /></el-icon><span style="margin-left: 4px">编辑团队</span>
            </el-button>
            <el-button :disabled="!transferCandidates.length" @click="openTransfer(null)">
              <el-icon><Switch /></el-icon><span style="margin-left: 4px">转让负责人</span>
            </el-button>
            <el-button type="danger" plain @click="dissolveTeam">
              <el-icon><Delete /></el-icon><span style="margin-left: 4px">解散团队</span>
            </el-button>
          </div>
          <div v-if="!transferCandidates.length" class="muted small" style="margin-top: 10px">
            团队暂时没有其他成员，邀请同学加入后才能转让负责人。
          </div>
        </div>
      </section>

      <section class="card mb-16">
        <div class="card-head">
          <h3>团队成员</h3>
          <div class="grow"></div>
          <span class="muted small">共 {{ members.length }} 人</span>
        </div>
        <el-table :data="members" style="width: 100%" empty-text="团队还没有成员">
          <el-table-column label="成员" min-width="200">
            <template #default="{ row }">
              <div class="flex-center gap-8">
                <el-avatar :size="34" class="member-avatar">{{ memberInitial(row) }}</el-avatar>
                <span style="font-weight: 600; font-size: 13px">{{ memberName(row) }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="账号" width="160">
            <template #default="{ row }">
              <span class="muted small">@{{ row.username }}</span>
            </template>
          </el-table-column>
          <el-table-column label="团队角色" width="120">
            <template #default="{ row }">
              <el-tag :type="row.memberRole === 'OWNER' ? 'warning' : 'info'" effect="light" size="small">
                {{ row.memberRole === 'OWNER' ? '负责人' : '成员' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="加入时间" width="170">
            <template #default="{ row }">{{ fmtDate(row.joinTime) }}</template>
          </el-table-column>
          <el-table-column v-if="isOwner" label="操作" width="190" align="right">
            <template #default="{ row }">
              <span v-if="row.userId === meId" class="muted small">本人</span>
              <div v-else class="table-actions" style="justify-content: flex-end">
                <el-button v-if="row.memberRole !== 'OWNER'" link type="primary" size="small" @click="openTransfer(row)">
                  设为负责人
                </el-button>
                <el-button link type="danger" size="small" @click="removeMember(row)">移除</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </section>

      <section class="card">
        <div class="card-head">
          <h3>团队项目</h3>
          <div class="grow"></div>
          <span class="muted small">共 {{ projects.length }} 个</span>
          <el-button type="primary" size="small" @click="projectVisible = true">
            <el-icon><Plus /></el-icon><span style="margin-left: 4px">新建项目</span>
          </el-button>
        </div>
        <div class="card-pad">
          <div v-if="projects.length" class="grid-cards">
            <div v-for="project in projects" :key="project.id" class="entity-card" @click="router.push('/projects/' + project.id)">
              <el-tag class="ec-badge" :type="statusMeta(project.status).type" effect="light" size="small">
                {{ statusMeta(project.status).label }}
              </el-tag>
              <div class="ec-top">
                <div class="entity-icon"><el-icon><Folder /></el-icon></div>
                <div style="min-width: 0">
                  <h3>{{ project.projectName }}</h3>
                  <div class="muted small">负责人：{{ project.ownerName || '-' }}</div>
                </div>
              </div>
              <div class="desc">{{ project.description || '暂无项目描述' }}</div>
              <div class="ec-meta">
                <span><el-icon style="vertical-align: -2px"><User /></el-icon> {{ project.memberCount || 0 }}</span>
                <span class="dot"></span>
                <span>{{ fmtDate(project.startDate) }} ~ {{ fmtDate(project.endDate) }}</span>
              </div>
            </div>
          </div>
          <div v-else class="empty-box">
            <el-icon><FolderOpened /></el-icon>
            <p>团队下还没有项目，先创建一个吧。</p>
            <el-button type="primary" @click="projectVisible = true">新建项目</el-button>
          </div>
        </div>
      </section>

      <el-dialog v-model="editVisible" title="编辑团队信息" width="480px" align-center @closed="resetEdit">
        <el-form ref="editRef" :model="editForm" :rules="editRules" label-position="top" @submit.prevent>
          <el-form-item label="团队名称" prop="teamName">
            <el-input v-model="editForm.teamName" maxlength="50" show-word-limit placeholder="例如：毕业设计小组" />
          </el-form-item>
          <el-form-item label="团队简介">
            <el-input v-model="editForm.description" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="说明团队目标与分工方式" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="editVisible = false">取消</el-button>
          <el-button type="primary" :loading="savingEdit" @click="saveEdit">保存</el-button>
        </template>
      </el-dialog>

      <el-dialog v-model="transferVisible" title="转让团队负责人" width="460px" align-center @closed="transferTarget = null">
        <p class="muted small" style="margin: 0 0 14px; line-height: 1.8">
          转让后你将变为普通成员，新负责人可以管理团队成员、编辑信息与解散团队。
        </p>
        <div v-if="transferCandidates.length" class="transfer-list">
          <div
            v-for="member in transferCandidates"
            :key="member.userId"
            class="transfer-item"
            :class="{ active: transferTarget === member.userId }"
            @click="transferTarget = member.userId"
          >
            <el-radio v-model="transferTarget" :value="member.userId">
              <span class="transfer-name">{{ memberName(member) }}</span>
              <span class="muted small">@{{ member.username }}</span>
            </el-radio>
          </div>
        </div>
        <div v-else class="empty-box" style="padding: 24px 0 8px">
          <p>团队里还没有其他成员可以接手。</p>
        </div>
        <template #footer>
          <el-button @click="transferVisible = false">取消</el-button>
          <el-button type="primary" :disabled="!transferTarget" :loading="transferring" @click="doTransfer">确认转让</el-button>
        </template>
      </el-dialog>

      <ProjectFormDialog
        v-model="projectVisible"
        :teams="team ? [team] : []"
        :team-id="teamId"
        @saved="onProjectSaved"
      />
    </template>

    <div v-else-if="!loading" class="card empty-box">
      <el-icon><WarningFilled /></el-icon>
      <p>团队不存在或已被解散。请确认链接是否正确，或返回团队列表查看。</p>
      <el-button type="primary" @click="router.push('/teams')">返回团队列表</el-button>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { projectApi, teamApi } from '../api'
import { useAuthStore } from '../stores/auth'
import { PROJECT_STATUS, fmtDate } from '../utils/format'
import ProjectFormDialog from '../components/ProjectFormDialog.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const teamId = computed(() => route.params.id)
const meId = computed(() => (auth.user ? auth.user.id : null))
const team = ref(null)
const members = ref([])
const projects = ref([])
const loading = ref(false)

const isOwner = computed(() => !!(team.value && team.value.myRole === 'OWNER'))
const isMember = computed(() => !!(team.value && team.value.myRole === 'MEMBER'))
const transferCandidates = computed(() => members.value.filter((member) => member.userId !== meId.value))

const editVisible = ref(false)
const savingEdit = ref(false)
const editRef = ref(null)
const editForm = reactive({ teamName: '', description: '' })
const editRules = {
  teamName: [{ required: true, message: '请填写团队名称', trigger: 'blur' }]
}

const transferVisible = ref(false)
const transferTarget = ref(null)
const transferring = ref(false)
const projectVisible = ref(false)

function memberName(member) {
  return member.realName || member.username || '未命名成员'
}

function memberInitial(member) {
  return memberName(member).slice(0, 1).toUpperCase()
}

function statusMeta(status) {
  return PROJECT_STATUS[status] || { label: status || '-', type: 'info' }
}

async function load() {
  loading.value = true
  const id = teamId.value
  try {
    team.value = await teamApi.detail(id)
  } catch (e) {
    team.value = null
    loading.value = false
    return
  }
  try {
    const [memberData, projectData] = await Promise.all([teamApi.members(id), projectApi.list(id)])
    members.value = memberData || []
    projects.value = projectData || []
    loading.value = false
  } catch (e) {

    loading.value = false
  }
}

async function refreshProjects() {
  projects.value = (await projectApi.list(teamId.value)) || []
}

async function copyCode() {
  const code = team.value && team.value.inviteCode
  if (!code) return
  try {
    if (!navigator.clipboard || !navigator.clipboard.writeText) throw new Error('clipboard unavailable')
    await navigator.clipboard.writeText(code)
    ElMessage.success('邀请码已复制：' + code)
  } catch (e) {
    ElMessage.info('邀请码：' + code)
  }
}

function openEdit() {
  editForm.teamName = team.value.teamName
  editForm.description = team.value.description || ''
  editVisible.value = true
}

function resetEdit() {
  if (editRef.value) editRef.value.resetFields()
}

async function saveEdit() {
  if (!editRef.value) return
  const valid = await editRef.value.validate().catch(() => false)
  if (!valid) return
  savingEdit.value = true
  try {
    await teamApi.update(teamId.value, {
      teamName: editForm.teamName.trim(),
      description: editForm.description || null
    })
    ElMessage.success('团队信息已更新')
    editVisible.value = false
    await load()
  } finally {
    savingEdit.value = false
  }
}

function openTransfer(member) {
  transferTarget.value = member ? member.userId : null
  transferVisible.value = true
}

async function doTransfer() {
  if (!transferTarget.value) return
  transferring.value = true
  try {
    await teamApi.transferOwner(teamId.value, transferTarget.value)
    ElMessage.success('负责人已转让')
    transferVisible.value = false
    transferTarget.value = null
    await load()
  } finally {
    transferring.value = false
  }
}

async function removeMember(member) {
  if (member.userId === meId.value) return
  const confirmed = await ElMessageBox.confirm(
    '确定将「' + memberName(member) + '」移出团队吗？移出后对方需要重新凭邀请码加入。',
    '移除成员',
    { type: 'warning', confirmButtonText: '移除', cancelButtonText: '取消' }
  )
    .then(() => true)
    .catch(() => false)
  if (!confirmed) return
  await teamApi.removeMember(teamId.value, member.userId)
  ElMessage.success('成员已移除')
  await load()
}

async function dissolveTeam() {
  const confirmed = await ElMessageBox.confirm(
    '解散后团队下的项目与任务都会被删除，且不可恢复。确定解散「' + team.value.teamName + '」吗？',
    '解散团队',
    { type: 'warning', confirmButtonText: '确认解散', confirmButtonClass: 'el-button--danger' }
  )
    .then(() => true)
    .catch(() => false)
  if (!confirmed) return
  await teamApi.dissolve(teamId.value)
  ElMessage.success('团队已解散')
  router.replace('/teams')
}

async function leaveTeam() {
  if (isOwner.value) return
  const confirmed = await ElMessageBox.confirm('退出后需要重新凭邀请码加入，确定退出吗？', '退出团队', {
    type: 'warning',
    confirmButtonText: '退出团队'
  })
    .then(() => true)
    .catch(() => false)
  if (!confirmed) return
  await teamApi.removeMember(teamId.value, meId.value)
  ElMessage.success('已退出团队')
  router.replace('/teams')
}

async function onProjectSaved() {
  try {
    await refreshProjects()
  } catch (e) {

  }
}

watch(() => route.params.id, load)
onMounted(load)
</script>

<style scoped>
.page-head .back-link { padding-left: 0; margin-bottom: 8px; }
.invite-row { display: flex; align-items: center; gap: 20px; flex-wrap: wrap; }
.invite-main { flex: 1; min-width: 240px; }
.invite-label { font-size: 12.5px; color: var(--muted); margin-bottom: 4px; }
.invite-code-lg { font-size: 30px; font-weight: 700; letter-spacing: 6px; line-height: 1.3; color: var(--ink); }
.invite-main p { margin: 2px 0 0; }
.stat-card .role-value { font-size: 22px; }
.member-avatar { background: var(--brand); color: #fff; font-size: 13px; }
.transfer-list { display: flex; flex-direction: column; gap: 8px; }
.transfer-item {
  border: 1px solid var(--border);
  border-radius: 9px;
  padding: 8px 12px;
  cursor: pointer;
  transition: border-color 0.15s, background 0.15s;
}
.transfer-item:hover { border-color: #cfd8fd; background: #f7f9fe; }
.transfer-item.active { border-color: var(--brand); background: var(--brand-soft); }
.transfer-item :deep(.el-radio) { width: 100%; margin-right: 0; }
.transfer-name { font-weight: 600; margin-right: 8px; }
@media (max-width: 700px) {
  .invite-row .el-button { width: 100%; }
}
</style>
