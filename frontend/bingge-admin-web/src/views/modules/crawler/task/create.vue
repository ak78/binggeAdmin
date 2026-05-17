<template>
  <div class="page-container">
    <el-row :gutter="16">
      <el-col :span="10">
        <el-card shadow="never" class="ai-card">
          <template #header>
            <span>AI 助手（可选）</span>
          </template>
          <div class="chat-list">
            <div v-for="(msg, idx) in chatMessages" :key="idx" :class="['chat-item', msg.role]">
              <span class="role">{{ msg.role === 'user' ? '我' : 'AI' }}：</span>
              <span>{{ msg.content }}</span>
            </div>
            <el-empty v-if="!chatMessages.length" description="描述爬取需求，AI 将填充右侧表单" :image-size="60" />
          </div>
          <el-input
            v-model="chatInput"
            type="textarea"
            :rows="3"
            placeholder="例如：每天早上8点爬取 example.com 的商品列表"
            @keyup.ctrl.enter="handleAiParse"
          />
          <el-button
            type="primary"
            class="ai-btn"
            :loading="aiLoading"
            :disabled="!chatInput.trim()"
            @click="handleAiParse"
          >
            发送并填表
          </el-button>
        </el-card>
      </el-col>

      <el-col :span="14">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>任务配置</span>
              <el-button @click="$router.back()">返回</el-button>
            </div>
          </template>

          <el-alert
            v-if="validateResult"
            :title="validateResult.passed ? '预验证通过' : '预验证未通过'"
            :type="validateResult.passed ? 'success' : 'error'"
            :closable="false"
            class="tip"
          >
            <ul v-if="validateResult.warnings.length" class="msg-list">
              <li v-for="(w, i) in validateResult.warnings" :key="'w' + i">{{ w }}</li>
            </ul>
            <ul v-if="validateResult.errors.length" class="msg-list error">
              <li v-for="(e, i) in validateResult.errors" :key="'e' + i">{{ e }}</li>
            </ul>
          </el-alert>

          <el-form ref="formRef" :model="form" :rules="rules" label-width="120px" class="task-form">
            <el-form-item label="任务名称" prop="name">
              <el-input v-model="form.name" placeholder="请输入任务名称" />
            </el-form-item>
            <el-form-item label="任务类型" prop="type">
              <el-select v-model="form.type" clearable placeholder="可选" style="width: 200px">
                <el-option v-for="o in TASK_TYPE_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="原始地址" prop="targetUrl">
              <el-input v-model="form.targetUrl" placeholder="https://example.com" />
            </el-form-item>
            <el-form-item label="鉴权 Token">
              <el-input v-model="form.authToken" type="password" show-password placeholder="可选" />
            </el-form-item>
            <el-form-item label="爬取规则" prop="crawlRulesText">
              <el-input
                v-model="form.crawlRulesText"
                type="textarea"
                :rows="8"
                placeholder='JSON，例如 {"selectors":{"title":"h1"}}'
              />
            </el-form-item>
            <el-form-item label="执行频率">
              <el-input v-model="form.cronExpr" placeholder="Cron 6 位，如 0 0 8 * * ?；留空仅手动" />
            </el-form-item>
            <el-form-item label="风控检查">
              <el-switch v-model="form.riskCheckEnabled" />
            </el-form-item>
            <el-form-item label="强制绕过 robots">
              <el-switch v-model="form.forceBypassRobots" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="submitting" @click="handleSubmit">保存创建</el-button>
              <el-button :loading="validating" @click="handleValidate">预爬虫验证</el-button>
              <el-button @click="resetForm">重置</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import { parseTaskForm, type AiChatMessage } from '@/api/modules/crawler/ai'
import { createTask, validateTask, type ValidateResponse } from '@/api/modules/crawler/task'
import { TASK_TYPE_OPTIONS } from '@/constants/crawlerStatus'
import type { CrawlerTaskForm } from '@/types/modules/crawler'

const router = useRouter()
const formRef = ref<FormInstance>()
const submitting = ref(false)
const validating = ref(false)
const aiLoading = ref(false)
const chatInput = ref('')
const chatMessages = ref<AiChatMessage[]>([])
const validateResult = ref<ValidateResponse | null>(null)

const defaultRules = '{\n  "selectors": {\n    "title": "h1"\n  }\n}'

const form = reactive({
  name: '',
  type: '',
  targetUrl: '',
  authToken: '',
  crawlRulesText: defaultRules,
  cronExpr: '',
  riskCheckEnabled: true,
  forceBypassRobots: false
})

const rules: FormRules = {
  name: [{ required: true, message: '请输入任务名称', trigger: 'blur' }],
  targetUrl: [{ required: true, message: '请输入目标地址', trigger: 'blur' }],
  crawlRulesText: [
    { required: true, message: '请输入爬取规则 JSON', trigger: 'blur' },
    {
      validator: (_r, v, cb) => {
        try {
          JSON.parse(v || '{}')
          cb()
        } catch {
          cb(new Error('爬取规则必须是合法 JSON'))
        }
      },
      trigger: 'blur'
    }
  ]
}

function buildPayload(): CrawlerTaskForm {
  return {
    name: form.name,
    type: form.type || undefined,
    targetUrl: form.targetUrl,
    authToken: form.authToken || undefined,
    crawlRules: JSON.parse(form.crawlRulesText || '{}'),
    cronExpr: form.cronExpr || undefined,
    riskCheckEnabled: form.riskCheckEnabled,
    forceBypassRobots: form.forceBypassRobots
  }
}

function applyAiFields(fields: Record<string, unknown>) {
  if (fields.name) form.name = String(fields.name)
  if (fields.targetUrl) form.targetUrl = String(fields.targetUrl)
  if (fields.authToken != null) form.authToken = String(fields.authToken)
  if (fields.cronExpr != null) form.cronExpr = String(fields.cronExpr)
  if (fields.crawlRules) {
    form.crawlRulesText = JSON.stringify(fields.crawlRules, null, 2)
  }
  if (fields.riskCheckEnabled != null) form.riskCheckEnabled = Boolean(fields.riskCheckEnabled)
  if (fields.forceBypassRobots != null) form.forceBypassRobots = Boolean(fields.forceBypassRobots)
  if (fields.type) form.type = String(fields.type)
}

async function handleAiParse() {
  const content = chatInput.value.trim()
  if (!content) return
  chatMessages.value.push({ role: 'user', content })
  chatInput.value = ''
  aiLoading.value = true
  try {
    const res = await parseTaskForm({
      messages: chatMessages.value,
      currentDraft: buildPayload() as unknown as Record<string, unknown>
    })
    applyAiFields(res.fields)
    const hint = res.hints?.join('；') || '已填充表单，请确认后保存'
    chatMessages.value.push({ role: 'assistant', content: hint })
    ElMessage.success('AI 已填充表单')
  } finally {
    aiLoading.value = false
  }
}

async function handleValidate() {
  await formRef.value?.validate()
  validating.value = true
  try {
    validateResult.value = await validateTask(buildPayload())
    if (validateResult.value.passed) {
      ElMessage.success('预验证通过')
    } else {
      ElMessage.warning('预验证存在问题，请查看提示')
    }
  } finally {
    validating.value = false
  }
}

async function handleSubmit() {
  await formRef.value?.validate()
  submitting.value = true
  try {
    const { id } = await createTask(buildPayload())
    ElMessage.success('创建成功')
    router.replace({ name: 'CrawlerTaskDetail', params: { taskId: String(id) } })
  } finally {
    submitting.value = false
  }
}

function resetForm() {
  form.name = ''
  form.type = ''
  form.targetUrl = ''
  form.authToken = ''
  form.crawlRulesText = defaultRules
  form.cronExpr = ''
  form.riskCheckEnabled = true
  form.forceBypassRobots = false
  validateResult.value = null
  chatMessages.value = []
}
</script>

<style scoped lang="scss">
.page-container {
  padding: 8px;
}

.ai-card {
  height: 100%;
}

.chat-list {
  max-height: 320px;
  overflow-y: auto;
  margin-bottom: 12px;
  padding: 8px;
  background: #f5f7fa;
  border-radius: 4px;
}

.chat-item {
  margin-bottom: 8px;
  font-size: 13px;
  line-height: 1.5;

  &.user .role {
    color: #409eff;
  }

  &.assistant .role {
    color: #67c23a;
  }
}

.ai-btn {
  margin-top: 8px;
  width: 100%;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.tip {
  margin-bottom: 16px;
}

.msg-list {
  margin: 4px 0 0;
  padding-left: 18px;

  &.error {
    color: #f56c6c;
  }
}

.task-form {
  max-width: 100%;
}
</style>
