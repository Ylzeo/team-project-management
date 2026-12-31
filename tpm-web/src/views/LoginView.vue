<template>
  <div class="auth-page">
    <aside class="auth-aside">
      <div class="auth-aside-inner">
        <div class="auth-logo">
          <div class="mark">T</div>
          <div>
            <div style="font-size: 16px; font-weight: 600; letter-spacing: 1px">团队项目管理系统</div>
            <div style="font-size: 11px; color: #9fb0d1; letter-spacing: 2px">TEAM PROJECT HUB</div>
          </div>
        </div>
        <h1>让团队协作<br />回归清晰与高效</h1>
        <p class="lead">
          从团队组建、项目拆解到任务看板与进度预警，把分散的沟通收拢到一条主线上，
          让每个人都清楚「现在该做什么、还差多少」。
        </p>
        <div class="auth-features">
          <div class="auth-feature">
            <div class="fi"><el-icon><Grid /></el-icon></div>
            <div>
              <strong>三态任务看板</strong>
              <span>待处理 / 进行中 / 已完成拖拽流转，状态变更全程留痕。</span>
            </div>
          </div>
          <div class="auth-feature">
            <div class="fi"><el-icon><Bell /></el-icon></div>
            <div>
              <strong>逾期与临期预警</strong>
              <span>截止前 24 小时自动提醒，逾期任务单独聚合，避免临门一脚。</span>
            </div>
          </div>
          <div class="auth-feature">
            <div class="fi"><el-icon><TrendCharts /></el-icon></div>
            <div>
              <strong>项目进度洞察</strong>
              <span>完成率、成员负载、团队统计一屏呈现，汇报有据可依。</span>
            </div>
          </div>
        </div>
        <div class="auth-foot">Spring Boot 3 · Vue 3 · Element Plus · ECharts</div>
      </div>
    </aside>

    <main class="auth-panel">
      <div class="auth-card">
        <h2>欢迎回来</h2>
        <p class="sub">登录后继续推进你的团队项目</p>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large" @submit.prevent="submit">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="请输入用户名" :prefix-icon="User" autocomplete="username" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              show-password
              placeholder="请输入密码"
              :prefix-icon="Lock"
              autocomplete="current-password"
              @keyup.enter="submit"
            />
          </el-form-item>
          <el-button type="primary" :loading="loading" class="w-full" size="large" @click="submit">登 录</el-button>
        </el-form>

        <div class="demo-tip">
          <div style="font-weight: 600; color: var(--ink-2); margin-bottom: 4px">演示账号（点击自动填充）</div>
          <div class="demo-accounts">
            <button type="button" class="demo-account" @click="fill('admin')">
              <strong>admin</strong><span>系统管理员 / 123456</span>
            </button>
            <button type="button" class="demo-account" @click="fill('zhangsan')">
              <strong>zhangsan</strong><span>普通成员 / 123456</span>
            </button>
          </div>
        </div>

        <div class="auth-switch">还没有账号？<router-link to="/register">立即注册</router-link></div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()

const formRef = ref(null)
const loading = ref(false)
const form = reactive({ username: '', password: '' })

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

function fill(username) {
  form.username = username
  form.password = '123456'
}

async function submit() {
  if (!formRef.value || loading.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await auth.login({ username: form.username.trim(), password: form.password })
    ElMessage.success('欢迎回来，' + auth.displayName)
    const redirect = route.query.redirect

    const fallback = auth.isAdmin ? '/admin/users' : '/'
    await router.replace(typeof redirect === 'string' && redirect.startsWith('/') ? redirect : fallback)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.demo-accounts { display: flex; gap: 10px; margin-top: 8px; flex-wrap: wrap; }
.demo-account {
  flex: 1;
  min-width: 140px;
  text-align: left;
  background: #fff;
  border: 1px solid #dfe6f5;
  border-radius: 8px;
  padding: 7px 10px;
  cursor: pointer;
  transition: border-color 0.15s, box-shadow 0.15s;
}
.demo-account:hover { border-color: var(--brand); box-shadow: 0 2px 10px rgba(79, 110, 247, 0.12); }
.demo-account strong { display: block; font-size: 12.5px; color: var(--brand); }
.demo-account span { font-size: 11px; color: var(--muted); }
</style>
