<template>
  <el-dialog
    :model-value="modelValue"
    :title="project ? '编辑项目' : '新建项目'"
    width="560px"
    align-center
    @update:model-value="onVisible"
    @closed="onClosed"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent>
      <el-form-item v-if="!project && !teamId" label="所属团队" prop="teamId">
        <el-select v-model="form.teamId" placeholder="选择团队" class="w-full">
          <el-option v-for="team in teams" :key="team.id" :label="team.teamName" :value="team.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="项目名称" prop="projectName">
        <el-input v-model="form.projectName" maxlength="100" show-word-limit placeholder="例如：毕业设计管理系统" />
      </el-form-item>
      <el-form-item label="项目描述">
        <el-input v-model="form.description" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="一句话说明项目目标与范围" />
      </el-form-item>
      <div class="form-grid">
        <el-form-item label="开始日期">
          <el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" class="w-full" />
        </el-form-item>
        <el-form-item label="结束日期">
          <el-date-picker v-model="form.endDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" class="w-full" />
        </el-form-item>
      </div>
      <div class="form-hint">创建者会自动成为项目负责人，可再邀请团队成员加入项目。</div>
    </el-form>
    <template #footer>
      <el-button @click="onVisible(false)">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { projectApi } from '../api'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  teams: { type: Array, default: () => [] },
  teamId: { type: [Number, String], default: null },
  project: { type: Object, default: null }
})

const emit = defineEmits(['update:modelValue', 'saved'])

const formRef = ref(null)
const saving = ref(false)
const form = reactive({
  teamId: null,
  projectName: '',
  description: '',
  startDate: null,
  endDate: null
})

const rules = {
  teamId: [{ required: true, message: '请选择所属团队', trigger: 'change' }],
  projectName: [{ required: true, message: '请填写项目名称', trigger: 'blur' }]
}

watch(
  () => props.modelValue,
  (visible) => {
    if (!visible) return
    if (props.project) {
      form.teamId = props.project.teamId
      form.projectName = props.project.projectName || ''
      form.description = props.project.description || ''
      form.startDate = props.project.startDate || null
      form.endDate = props.project.endDate || null
    } else {
      form.teamId = props.teamId || null
      form.projectName = ''
      form.description = ''
      form.startDate = null
      form.endDate = null
    }
    if (formRef.value) formRef.value.clearValidate()
  }
)

function onVisible(value) {
  emit('update:modelValue', value)
}

function onClosed() {
  if (formRef.value) formRef.value.resetFields()
}

async function submit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  if (form.startDate && form.endDate && form.endDate < form.startDate) {
    ElMessage.warning('结束日期不能早于开始日期')
    return
  }
  saving.value = true
  try {
    const payload = {
      projectName: form.projectName.trim(),
      description: form.description || null,
      startDate: form.startDate || null,
      endDate: form.endDate || null
    }
    let saved = null
    if (props.project) {
      saved = await projectApi.update(props.project.id, payload)
      ElMessage.success('项目已更新')
    } else {
      saved = await projectApi.create(Object.assign({ teamId: form.teamId }, payload))
      ElMessage.success('项目已创建')
    }
    emit('saved', saved)
    onVisible(false)
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0 14px; }
.form-hint { color: var(--muted); font-size: 12px; line-height: 1.6; margin-top: 2px; }
</style>
