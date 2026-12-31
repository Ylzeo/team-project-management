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
        <h1>加入团队<br />从一个账号开始</h1>
        <p class="lead">
          注册后即可创建团队、邀请成员、拆解项目任务。团队负责人凭邀请码拉人，
          项目负责人按成员负载分派任务，进度与预警自动汇总。
        </p>
        <div class="auth-features">
          <div class="auth-feature">
            <div class="fi"><el-icon><UserFilled /></el-icon></div>
            <div>
              <strong>角色清晰</strong>
              <span>系统管理员、项目经理、普通成员三层角色，权限边界明确。</span>
            </div>
          </div>
          <div class="auth-feature">
            <div class="fi"><el-icon><Connection /></el-icon></div>
            <div>
              <strong>邀请码入队</strong>
              <span>8 位邀请码即插即用，无需管理员逐一手工添加。</span>
            </div>
          </div>
        </div>
        <div class="auth-foot">已经有账号？<router-link to="/login" style="color: #9fb4ff">直接登录</router-link></div>
      </div>
    </aside>

    <main class="auth-panel">
      <div class="auth-card" style="max-width: 420px">
        <h2>创建账号</h2>
        <p class="sub">填写基本信息，注册后默认成为普通成员</p>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="4-20 位字母、数字或下划线" autocomplete="username" />
          </el-form-item>
          <el-form-item label="真实姓名" prop="realName">
            <el-input v-model="form.realName" placeholder="用于任务分派与成员列表展示" />
          </el-form-item>
          <div class="form-grid">
            <el-form-item label="密码" prop="password">
              <el-input v-model="form.password" type="password" show-password placeholder="6-20 位" autocomplete="new-password" />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input v-model="form.confirmPassword" type="password" show-password placeholder="再次输入密码" autocomplete="new-password" />
            </el-form-item>
          </div>
          <div class="form-grid">
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="form.email" placeholder="选填" />
            </el-form-item>
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="form.phone" placeholder="选填" maxlength="11" />
            </el-form-item>
          </div>
          <el-button type="primary" :loading="loading" class="w-full" size="large" @click="submit">注 册</el-button>
        </el-form>
        <div class="auth-switch">已有账号？<router-link to="/login">返回登录</router-link></div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '../api'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)
const form = reactive({
  username: '',
  realName: '',
  password: '',
  confirmPassword: '',
  email: '',
  phone: ''
})

function checkConfirm(rule, value, callback) {
  if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{4,20}$/, message: '4-20 位字母、数字或下划线', trigger: 'blur' }
  ],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度为 6-20 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: checkConfirm, trigger: 'blur' }
  ],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  phone: [{ pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }]
}

async function submit() {
  if (!formRef.value || loading.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await authApi.register({
      username: form.username.trim(),
      realName: form.realName.trim(),
      password: form.password,
      confirmPassword: form.confirmPassword,
      email: form.email || null,
      phone: form.phone || null
    })
    ElMessage.success('注册成功，请使用新账号登录')
    router.push('/login')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0 14px; }
</style>
