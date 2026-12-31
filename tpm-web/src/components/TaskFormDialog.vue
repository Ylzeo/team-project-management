<template>
  <el-dialog
    :model-value="modelValue"
    :title="task ? '编辑任务' : '新建任务'"
    width="580px"
    align-center
    @update:model-value="onVisible"
    @closed="onClosed"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent>
      <el-form-item label="任务标题" prop="taskName">
        <el-input v-model="form.taskName" maxlength="100" show-word-limit placeholder="例如：完成团队成员的增删改查接口联调" />
      </el-form-item>
      <el-form-item label="任务描述">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="3"
          maxlength="1000"
          show-word-limit
          placeholder="补充验收标准、参考资料或注意事项"
        />
      </el-form-item>
      <div class="form-grid">
        <el-form-item label="优先级" prop="priority">
          <el-select v-model="form.priority" class="w-full">
            <el-option v-for="item in priorityOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="负责人">
          <el-select
            v-model="form.assigneeId"
            :disabled="task && !canAssign"
            clearable
            placeholder="暂不指派（待认领）"
            class="w-full"
          >
            <el-option
              v-for="member in memberOptions"
              :key="member.userId"
              :label="member.realName || member.username"
              :value="member.userId"
            />
          </el-select>
          <div v-if="task && !canAssign" class="form-hint">只有项目负责人或任务创建者可以更换负责人。</div>
        </el-form-item>
      </div>
      <el-form-item label="截止时间">
        <el-date-picker
          v-model="form.dueDate"
          type="datetime"
          value-format="YYYY-MM-DD HH:mm:ss"
          placeholder="不填表示没有截止时间"
          class="w-full"
        />
        <div class="form-hint">临近截止（24 小时内）与已逾期任务会自动进入预警中心。</div>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="onVisible(false)">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { projectApi, taskApi } from '../api'
import { useAuthStore } from '../stores/auth'
import { PRIORITY_OPTIONS } from '../utils/format'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  projectId: { type: [Number, String], default: null },
  task: { type: Object, default: null },
  members: { type: Array, default: () => [] },
  canManageProject: { type: Boolean, default: false }
})

const emit = defineEmits(['update:modelValue', 'saved'])

const auth = useAuthStore()
const formRef = ref(null)
const saving = ref(false)
const internalMembers = ref([])
const loadedCanManage = ref(false)
let loadSeq = 0
const priorityOptions = PRIORITY_OPTIONS
const form = reactive({
  taskName: '',
  description: '',
  priority: 'MEDIUM',
  assigneeId: null,
  dueDate: null
})

const rules = {
  taskName: [{ required: true, message: '请填写任务标题', trigger: 'blur' }],
  priority: [{ required: true, message: '请选择优先级', trigger: 'change' }]
}

function isCurrentUser(id) {
  const myId = auth.user ? auth.user.id : null
  return id !== null && id !== undefined && myId !== null && myId !== undefined && String(id) === String(myId)
}

const memberOptions = computed(() => {
  return props.members && props.members.length ? props.members : internalMembers.value
})

const canAssign = computed(() => {
  if (!props.task) return true
  if (props.canManageProject) return true
  return isCurrentUser(props.task.creatorId) || loadedCanManage.value
})

watch(
  () => props.modelValue,
  async (visible) => {
    if (!visible) return
    const seq = ++loadSeq
    loadedCanManage.value = false
    internalMembers.value = props.members || []
    if (props.task) {
      form.taskName = props.task.taskName || ''
      form.description = props.task.description || ''
      form.priority = props.task.priority || 'MEDIUM'
      form.assigneeId = props.task.assigneeId || null
      form.dueDate = props.task.dueDate || null
    } else {
      form.taskName = ''
      form.description = ''
      form.priority = 'MEDIUM'
      form.assigneeId = null
      form.dueDate = null
    }
    if (formRef.value) formRef.value.clearValidate()

    if (props.task) {
      const needMembers = !props.members || !props.members.length
      const needRole = !props.canManageProject
      if (needMembers || needRole) {
        try {
          const [members, project] = await Promise.all([
            needMembers ? projectApi.members(props.task.projectId) : Promise.resolve(props.members),
            needRole ? projectApi.detail(props.task.projectId) : Promise.resolve(null)
          ])
          if (seq !== loadSeq || !props.modelValue) return
          if (needMembers) internalMembers.value = members || []
          if (project) loadedCanManage.value = project.myRole === 'MANAGER'
        } catch (e) {
          if (seq === loadSeq) loadedCanManage.value = false
        }
      }
    }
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
  saving.value = true
  try {
    const payload = {
      taskName: form.taskName.trim(),
      description: form.description || null,
      priority: form.priority,
      dueDate: form.dueDate || null
    }
    if (props.task) {
      await taskApi.update(props.task.id, payload)
      if (canAssign.value && (props.task.assigneeId || null) !== (form.assigneeId || null)) {
        await taskApi.assign(props.task.id, form.assigneeId || null)
      }
      ElMessage.success('任务已更新')
      emit('saved', 'updated')
    } else {
      await taskApi.create(Object.assign({ projectId: props.projectId }, payload, { assigneeId: form.assigneeId || null }))
      ElMessage.success('任务已创建')
      emit('saved', 'created')
    }
    onVisible(false)
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 16px;
}
.form-hint {
  color: var(--muted);
  font-size: 12px;
  line-height: 1.6;
  margin-top: 6px;
}
</style>
