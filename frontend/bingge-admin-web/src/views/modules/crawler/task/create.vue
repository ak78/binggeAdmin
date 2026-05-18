<template>
  <div class="page-container">
    <el-card shadow="never" class="ai-card" :body-style="{ padding: '12px 16px' }">
      <template #header>
        <div class="card-header">
          <span>AI 助手（可选）</span>
          <el-button size="small" @click="$router.back()">返回</el-button>
        </div>
      </template>
      <div v-if="chatMessages.length" class="chat-list">
        <div v-for="(msg, idx) in chatMessages" :key="idx" :class="['chat-item', msg.role]">
          <span class="role">{{ msg.role === 'user' ? '我' : 'AI' }}：</span>
          <span class="content">{{ msg.content }}</span>
        </div>
      </div>
      <div class="ai-input-row">
        <el-input
          v-model="chatInput"
          type="textarea"
          :rows="2"
          resize="none"
          placeholder="描述爬取需求，AI 将填充下方表单，例如：每天早上8点爬取 example.com 的商品列表"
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
      </div>
    </el-card>

    <el-card shadow="never" class="form-card">
      <template #header>
        <span>任务配置</span>
      </template>

      <ValidateResultPanel :result="validateResult" />

      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px" class="task-form">
        <el-form-item label="任务名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入任务名称" />
        </el-form-item>
        <el-form-item label="任务类型" prop="type">
          <el-select
            v-model="form.type"
            filterable
            allow-create
            clearable
            default-first-option
            placeholder="选择已有类型或输入新类型"
            style="width: 100%; max-width: 360px"
          >
            <el-option v-for="t in taskTypes" :key="t" :label="t" :value="t" />
            <el-option v-for="o in TASK_TYPE_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="原始地址" prop="targetUrl">
          <el-input v-model="form.targetUrl" placeholder="https://example.com/list" />
        </el-form-item>
        <el-form-item label="请求头">
          <RequestHeadersEditor v-model="crawlRulesModel.requestHeaders" @update:model-value="syncCrawlRules" />
        </el-form-item>
        <el-form-item label="爬取规则" prop="crawlRules">
          <VisualCrawlRulesEditor
            v-model="form.crawlRules"
            :target-url="form.targetUrl"
            @update:model-value="onCrawlRulesChange"
          />
        </el-form-item>
        <el-form-item label="执行频率">
          <CronSchedulePicker v-model="form.cronExpr" />
        </el-form-item>

        <el-collapse v-model="riskCollapse" class="risk-collapse">
          <el-collapse-item name="risk">
            <template #title>
              <span class="collapse-title">高级选项：风控与 robots</span>
            </template>
            <el-alert type="info" :closable="false" show-icon class="risk-tip">
              <p><strong>风控检查</strong>：开启后会读取目标站点的 robots.txt，若禁止爬取则需关闭或勾选「强制绕过」。</p>
              <p><strong>强制绕过 robots</strong>：忽略 robots.txt 限制，仅建议在自有站点或已获授权时使用。</p>
            </el-alert>
            <el-form-item label="风控检查">
              <el-switch v-model="form.riskCheckEnabled" />
              <el-text type="info" size="small" class="switch-hint">默认开启</el-text>
            </el-form-item>
            <el-form-item label="强制绕过 robots">
              <el-switch v-model="form.forceBypassRobots" />
              <el-text type="info" size="small" class="switch-hint">默认关闭</el-text>
            </el-form-item>
          </el-collapse-item>
        </el-collapse>

        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="handleSubmit">保存创建</el-button>
          <el-button :loading="validating" @click="handleValidate">预爬虫验证</el-button>
          <el-button @click="resetForm">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import { parseTaskForm, type AiChatMessage } from '@/api/modules/crawler/ai'
import { createTask, fetchTaskTypes, validateTask, type ValidateResponse } from '@/api/modules/crawler/task'
import CronSchedulePicker from '@/components/crawler/CronSchedulePicker.vue'
import RequestHeadersEditor from '@/components/crawler/RequestHeadersEditor.vue'
import ValidateResultPanel from '@/components/crawler/ValidateResultPanel.vue'
import VisualCrawlRulesEditor from '@/components/crawler/VisualCrawlRulesEditor.vue'
import { TASK_TYPE_OPTIONS } from '@/constants/crawlerStatus'
import {
  defaultCrawlRules,
  fromApiCrawlRules,
  hasValidCrawlFields,
  toApiCrawlRules,
  type CrawlRulesModel
} from '@/types/crawlRules'
import type { CrawlerTaskForm } from '@/types/modules/crawler'

const router = useRouter()
const formRef = ref<FormInstance>()
const submitting = ref(false)
const validating = ref(false)
const aiLoading = ref(false)
const chatInput = ref('')
const chatMessages = ref<AiChatMessage[]>([])
const validateResult = ref<ValidateResponse | null>(null)
const taskTypes = ref<string[]>([])
const riskCollapse = ref<string[]>([])

const crawlRulesModel = ref<CrawlRulesModel>(defaultCrawlRules())

const form = reactive({
  name: '',
  type: '',
  targetUrl: '',
  crawlRules: toApiCrawlRules(defaultCrawlRules()) as Record<string, unknown>,
  cronExpr: '',
  riskCheckEnabled: true,
  forceBypassRobots: false
})

const rules: FormRules = {
  name: [{ required: true, message: '请输入任务名称', trigger: 'blur' }],
  targetUrl: [{ required: true, message: '请输入目标地址', trigger: 'blur' }],
  crawlRules: [
    {
      validator: (_r, _v, cb) => {
        const model = fromApiCrawlRules(form.crawlRules)
        if (hasValidCrawlFields(model)) {
          cb()
        } else {
          cb(new Error('请至少配置一个有效的字段名与 CSS 选择器'))
        }
      },
      trigger: 'change'
    }
  ]
}

function syncCrawlRules() {
  form.crawlRules = toApiCrawlRules({
    ...crawlRulesModel.value,
    requestHeaders: crawlRulesModel.value.requestHeaders
  }) as Record<string, unknown>
}

function onCrawlRulesChange(rules: Record<string, unknown>) {
  form.crawlRules = rules
  crawlRulesModel.value = fromApiCrawlRules(rules)
}

function buildPayload(): CrawlerTaskForm {
  return {
    name: form.name,
    type: form.type || undefined,
    targetUrl: form.targetUrl,
    crawlRules: form.crawlRules,
    cronExpr: form.cronExpr || undefined,
    riskCheckEnabled: form.riskCheckEnabled,
    forceBypassRobots: form.forceBypassRobots
  }
}

function applyAiFields(fields: Record<string, unknown>) {
  if (fields.name) form.name = String(fields.name)
  if (fields.targetUrl) form.targetUrl = String(fields.targetUrl)
  if (fields.cronExpr != null) form.cronExpr = String(fields.cronExpr)
  if (fields.crawlRules && typeof fields.crawlRules === 'object') {
    onCrawlRulesChange(fields.crawlRules as Record<string, unknown>)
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
      ElMessage.warning('预验证存在问题，请查看下方明细')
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
  crawlRulesModel.value = defaultCrawlRules()
  form.crawlRules = toApiCrawlRules(crawlRulesModel.value) as Record<string, unknown>
  form.cronExpr = ''
  form.riskCheckEnabled = true
  form.forceBypassRobots = false
  validateResult.value = null
  chatMessages.value = []
}

onMounted(async () => {
  try {
    taskTypes.value = await fetchTaskTypes()
  } catch {
    taskTypes.value = []
  }
})
</script>

<style scoped lang="scss">
.page-container {
  padding: 8px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.ai-card {
  :deep(.el-card__header) {
    padding: 10px 16px;
  }
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 14px;
}

.chat-list {
  max-height: 96px;
  overflow-y: auto;
  margin-bottom: 8px;
  padding: 6px 8px;
  background: #f5f7fa;
  border-radius: 4px;
}

.chat-item {
  margin-bottom: 4px;
  font-size: 12px;
  line-height: 1.4;

  .content {
    word-break: break-word;
  }

  &.user .role {
    color: #409eff;
  }

  &.assistant .role {
    color: #67c23a;
  }
}

.ai-input-row {
  display: flex;
  gap: 8px;
  align-items: flex-end;

  :deep(.el-textarea) {
    flex: 1;
  }
}

.ai-btn {
  flex-shrink: 0;
  margin-bottom: 0;
}

.task-form {
  max-width: 100%;
}

.risk-collapse {
  margin-bottom: 16px;
  max-width: 900px;
}

.collapse-title {
  font-weight: 500;
}

.risk-tip {
  margin-bottom: 16px;

  p {
    margin: 4px 0;
    font-size: 13px;
    line-height: 1.6;
  }
}

.switch-hint {
  margin-left: 8px;
}
</style>
