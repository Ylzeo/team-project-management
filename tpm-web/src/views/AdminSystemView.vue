<template>
  <div class="page">
    <div class="page-head">
      <div class="grow">
        <h1 class="page-title">系统监控与配置</h1>
      </div>
      <el-button :loading="loading" @click="load">
        <el-icon><Refresh /></el-icon><span style="margin-left: 4px">刷新</span>
      </el-button>
    </div>

    <div v-loading="loading">

      <div class="card card-pad section">
        <h2 class="section-title">运行环境</h2>
        <div class="metric-grid">
          <div class="metric">
            <span class="metric-label">运行时长</span>
            <strong class="metric-value">{{ status.uptime || '—' }}</strong>
            <span class="metric-sub">启动于 {{ status.startTime || '—' }}</span>
          </div>
          <div class="metric">
            <span class="metric-label">数据库</span>
            <strong class="metric-value">
              {{ status.dbConnected ? '已连接' : '未连接' }}
            </strong>
            <span class="metric-sub">{{ status.dbProduct }} {{ status.dbVersion }}</span>
          </div>
          <div class="metric">
            <span class="metric-label">堆内存</span>
            <strong class="metric-value">{{ status.heapUsedMb }} / {{ status.heapMaxMb }} MB</strong>
            <span class="metric-sub">已用 / 上限</span>
          </div>
          <div class="metric">
            <span class="metric-label">运行平台</span>
            <strong class="metric-value">{{ status.javaVersion || '—' }}</strong>
            <span class="metric-sub">{{ status.osName }} · {{ status.processors }} 核</span>
          </div>
        </div>
      </div>

      <div class="card card-pad section">
        <h2 class="section-title">数据总量</h2>
        <div class="metric-grid">
          <div class="metric">
            <span class="metric-label">用户</span>
            <strong class="metric-value">{{ counts.users }}</strong>
            <span class="metric-sub">其中可用管理员 {{ counts.admins }} 人</span>
          </div>
          <div class="metric">
            <span class="metric-label">团队</span>
            <strong class="metric-value">{{ counts.teams }}</strong>
            <span class="metric-sub">不含已解散</span>
          </div>
          <div class="metric">
            <span class="metric-label">项目</span>
            <strong class="metric-value">{{ counts.projects }}</strong>
            <span class="metric-sub">不含已删除</span>
          </div>
          <div class="metric">
            <span class="metric-label">任务</span>
            <strong class="metric-value">{{ counts.tasks }}</strong>
            <span class="metric-sub">累计</span>
          </div>
          <div class="metric">
            <span class="metric-label">评论</span>
            <strong class="metric-value">{{ counts.comments }}</strong>
            <span class="metric-sub">累计</span>
          </div>
          <div class="metric">
            <span class="metric-label">近 7 日新增</span>
            <strong class="metric-value">
              {{ recent.users + recent.teams + recent.projects + recent.tasks }}
            </strong>
            <span class="metric-sub">
              用户 {{ recent.users }} · 团队 {{ recent.teams }} · 项目 {{ recent.projects }} · 任务 {{ recent.tasks }}
            </span>
          </div>
        </div>
      </div>

      <div class="card card-pad section">
        <div class="section-head">
          <div>
            <h2 class="section-title">系统配置</h2>
          </div>
        </div>
        <el-table :data="configs" style="width: 100%" empty-text="没有配置项">
          <el-table-column prop="configName" label="配置项" min-width="180">
            <template #default="{ row }">
              <strong>{{ row.configName }}</strong>
              <div class="muted small mono">{{ row.configKey }}</div>
            </template>
          </el-table-column>
          <el-table-column prop="remark" label="说明" min-width="260" show-overflow-tooltip />
          <el-table-column label="当前值" width="230">
            <template #default="{ row }">
              <el-input v-model="row.configValue" size="small" maxlength="500" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="90">
            <template #default="{ row }">
              <el-button link type="primary" :loading="savingKey === row.configKey" @click="save(row)">保存</el-button>
            </template>
          </el-table-column>
          <el-table-column label="更新时间" width="160">
            <template #default="{ row }">{{ fmtDateTime(row.updateTime) }}</template>
          </el-table-column>
        </el-table>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '../api'
import { fmtDateTime } from '../utils/format'

const loading = ref(false)
const savingKey = ref('')
const status = ref({})
const configs = ref([])

const counts = computed(() => status.value.counts || {})
const recent = computed(() => status.value.recent || {})

async function load() {
  loading.value = true
  try {
    const [statusData, configList] = await Promise.all([adminApi.status(), adminApi.configs()])
    status.value = statusData || {}
    configs.value = (configList || []).map((item) => ({ ...item }))
  } finally {
    loading.value = false
  }
}

async function save(row) {
  savingKey.value = row.configKey
  try {
    await adminApi.updateConfig({ configKey: row.configKey, configValue: row.configValue })
    ElMessage.success(`「${row.configName}」已保存`)
    await load()
  } finally {
    savingKey.value = ''
  }
}

onMounted(load)
</script>

<style scoped>
.section { margin-bottom: 16px; }
.section-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}
.section-title {
  margin: 0 0 4px;
  font-size: 15px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}
.section-sub {
  margin: 0;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
}
.metric-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 12px;
}
.metric {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 14px 16px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 10px;
  background: var(--el-fill-color-blank);
}
.metric-label { font-size: 12px; color: var(--el-text-color-secondary); }
.metric-value { font-size: 20px; line-height: 1.3; color: var(--el-text-color-primary); }
.metric-sub { font-size: 12px; color: var(--el-text-color-secondary); line-height: 1.5; }
.mono { font-family: ui-monospace, Consolas, monospace; }
.tip { margin: 14px 2px 0; line-height: 1.7; }
</style>
