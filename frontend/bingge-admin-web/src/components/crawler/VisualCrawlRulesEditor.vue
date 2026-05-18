<template>
  <div class="visual-rules">
    <el-alert type="info" :closable="false" show-icon class="hint">
      出现「拒绝了连接请求」时，请改用<strong>代理嵌入</strong>（经后端拉取，可访问内网并携带请求头）。
      公网页面也可试<strong>浏览器直链</strong>；仍失败则用「新窗口打开」。
    </el-alert>

    <div class="preview-toolbar">
      <el-radio-group v-model="previewKind" size="small">
        <el-radio-button label="page">网页</el-radio-button>
        <el-radio-button label="json">JSON 接口</el-radio-button>
      </el-radio-group>
      <el-radio-group v-if="previewKind === 'page'" v-model="pageEmbedMode" size="small">
        <el-radio-button label="proxy">代理嵌入</el-radio-button>
        <el-radio-button label="direct">浏览器直链</el-radio-button>
      </el-radio-group>
      <el-button type="primary" :loading="previewLoading" :disabled="!targetUrl?.trim()" @click="loadPreview">
        加载预览
      </el-button>
      <el-button :disabled="!previewPageUrl" @click="openPreviewInNewTab(previewPageUrl)">
        新窗口打开
      </el-button>
      <el-button v-if="previewVisible && iframeSrc" @click="closePreview">关闭预览</el-button>
      <el-text v-if="previewMeta" type="info" size="small">{{ previewMeta }}</el-text>
    </div>

    <el-alert
      v-if="previewVisible && previewKind === 'page' && pageEmbedMode === 'direct' && hasHeaders"
      type="warning"
      :closable="false"
      show-icon
      class="header-warn"
    >
      直链模式<strong>不会</strong>携带自定义请求头；请改用「代理嵌入」或「新窗口打开」。
    </el-alert>

    <el-collapse v-model="previewCollapse" class="preview-collapse">
      <el-collapse-item name="preview">
        <template #title>
          <span class="collapse-title">响应预览</span>
          <el-tag v-if="previewMeta" type="info" size="small" class="meta-tag">{{ previewMeta }}</el-tag>
          <el-tag v-if="previewPicker.picking" type="primary" size="small">点选中</el-tag>
        </template>

        <div v-if="previewKind === 'json'" class="preview-box">
          <pre v-if="jsonPreviewText" class="json-pre">{{ jsonPreviewText }}</pre>
          <el-empty v-else description="点击「加载预览」获取 JSON" :image-size="60" />
        </div>

        <div
          v-else
          class="preview-box html-box"
          :class="{ 'is-picking': previewPicker.picking }"
        >
          <div class="preview-readonly-tip">
            <template v-if="previewPicker.picking">
              <el-tag type="primary" size="small">点选模式</el-tag>
              在上方预览中点击目标元素，将自动填入下方规则（Esc 取消）
            </template>
            <template v-else-if="!previewVisible">
              选择嵌入方式后点击「加载预览」
            </template>
            <template v-else-if="pageEmbedMode === 'proxy'">
              代理嵌入支持<strong>点选拾取</strong>；完整交互请「新窗口打开」
            </template>
            <template v-else>
              直链无法点选，请改用「代理嵌入」
            </template>
          </div>
          <iframe
            v-if="iframeSrc"
            ref="previewIframeRef"
            :key="iframeKey"
            class="preview-iframe"
            :src="iframeSrc"
            :sandbox="iframeSandbox"
            title="页面预览"
            referrerpolicy="no-referrer-when-downgrade"
            @load="previewPicker.onIframeLoad"
          />
          <el-empty v-else description="点击「加载预览」" :image-size="60" />
        </div>
      </el-collapse-item>
    </el-collapse>

    <div class="rules-section">
      <div class="panel-title">规则配置</div>
        <el-radio-group v-model="model.mode" class="mode-switch" @change="emitRules">
          <el-radio label="single">单页抓取</el-radio>
          <el-radio label="pipeline">多页流转（A → B）</el-radio>
        </el-radio-group>

        <template v-if="model.mode === 'single'">
          <FieldRowsEditor
            :fields="model.fields"
            :target-url="targetUrl"
            :preview-url="previewPageUrl"
            :crawl-rules-payload="apiPayload"
            @update:fields="onSingleFieldsChange"
          />
        </template>

        <template v-else>
          <el-tabs v-model="activeStep" type="card" class="step-tabs">
            <el-tab-pane
              v-for="(step, idx) in model.steps"
              :key="idx"
              :label="step.name || `步骤${idx + 1}`"
              :name="String(idx)"
            >
              <el-form-item v-if="idx > 0" label="本步 URL" label-width="88px">
                <el-input
                  v-model="step.url"
                  placeholder="留空则从上一页链接跳转；可填固定详情页模板"
                  @change="emitRules"
                />
              </el-form-item>
              <FieldRowsEditor
                :fields="step.fields"
                :target-url="targetUrl"
                :preview-url="stepUrlForPreview(idx)"
                :crawl-rules-payload="apiPayload"
                @update:fields="(f) => onStepFieldsChange(idx, f)"
              />
              <template v-if="idx === 0">
                <el-divider content-position="left">跳转到下一页</el-divider>
                <el-form-item label="启用跟链" label-width="88px">
                  <el-switch v-model="step.follow!.enabled" @change="emitRules" />
                </el-form-item>
                <template v-if="step.follow?.enabled">
                  <el-form-item label="链接选择器" label-width="88px">
                    <el-input
                      v-model="step.follow!.linkSelector"
                      placeholder="如 a.item-link"
                      @change="emitRules"
                    />
                  </el-form-item>
                  <el-form-item label="链接属性" label-width="88px">
                    <el-input v-model="step.follow!.linkAttr" placeholder="href" @change="emitRules" />
                  </el-form-item>
                  <el-form-item label="最多跟进" label-width="88px">
                    <el-input-number v-model="step.follow!.maxFollow" :min="1" :max="50" @change="emitRules" />
                  </el-form-item>
                  <el-alert type="info" :closable="false" show-icon>
                    将从列表页按选择器取出链接，依次进入「{{ model.steps[1]?.name || '详情页' }}」抓取。
                  </el-alert>
                </template>
              </template>
            </el-tab-pane>
          </el-tabs>
        </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, provide, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { createEmbedSession, previewTarget } from '@/api/modules/crawler/task'
import { useIframeElementPicker } from '@/composables/useIframeElementPicker'
import { PREVIEW_PICKER_KEY } from '@/constants/previewPicker'
import FieldRowsEditor from '@/components/crawler/FieldRowsEditor.vue'
import {
  buildEmbedIframeSrc,
  buildFetchHeaders,
  hasCustomRequestHeaders,
  openPreviewInNewTab,
  resolvePreviewUrl,
  suggestProxyEmbed,
  type PageEmbedMode
} from '@/utils/crawlerPreview'
import {
  defaultCrawlRules,
  fromApiCrawlRules,
  toApiCrawlRules,
  type CrawlFieldRow,
  type CrawlRulesModel
} from '@/types/crawlRules'

const props = defineProps<{
  modelValue: Record<string, unknown>
  targetUrl: string
}>()

const emit = defineEmits<{
  'update:modelValue': [value: Record<string, unknown>]
}>()

const model = ref<CrawlRulesModel>(defaultCrawlRules())
const previewLoading = ref(false)
const previewVisible = ref(false)
const previewKind = ref<'page' | 'json'>('page')
const pageEmbedMode = ref<PageEmbedMode>('proxy')
const previewIframeRef = ref<HTMLIFrameElement | null>(null)
const iframeSrc = ref('')
const iframeKey = ref(0)

const previewPicker = useIframeElementPicker(previewIframeRef, () =>
  Boolean(
    previewVisible.value &&
      previewKind.value === 'page' &&
      pageEmbedMode.value === 'proxy' &&
      iframeSrc.value
  )
)
provide(PREVIEW_PICKER_KEY, previewPicker)
const jsonPreviewText = ref('')
const previewMeta = ref('')
const activeStep = ref('0')
/** 响应预览折叠面板，默认展开 */
const previewCollapse = ref<string[]>(['preview'])

const apiPayload = computed(() => toApiCrawlRules(model.value))
const hasHeaders = computed(() => hasCustomRequestHeaders(apiPayload.value))

/** 代理模式禁止 iframe 内执行脚本，防止 SPA 拖死主页面 */
const iframeSandbox = computed(() =>
  pageEmbedMode.value === 'proxy'
    ? 'allow-same-origin'
    : 'allow-scripts allow-same-origin allow-forms'
)

const previewPageUrl = computed(() => {
  const stepIdx = model.value.mode === 'pipeline' ? Number(activeStep.value) : 0
  const stepUrl =
    model.value.mode === 'pipeline' ? model.value.steps[stepIdx]?.url : undefined
  return resolvePreviewUrl(props.targetUrl, stepUrl)
})

function emitRules() {
  emit('update:modelValue', apiPayload.value)
}

function onSingleFieldsChange(fields: CrawlFieldRow[]) {
  model.value.fields = fields
  emitRules()
}

function onStepFieldsChange(index: number, fields: CrawlFieldRow[]) {
  model.value.steps[index].fields = fields
  emitRules()
}

function closePreview() {
  previewPicker.stopPick()
  iframeSrc.value = ''
  iframeKey.value += 1
  previewVisible.value = false
  previewMeta.value = ''
}

function stepUrlForPreview(idx: number) {
  const step = model.value.steps[idx]
  if (step?.url?.trim()) return step.url.trim()
  return props.targetUrl
}

async function loadJsonPreview(url: string) {
  const headers = buildFetchHeaders(apiPayload.value)
  try {
    const res = await fetch(url, {
      method: 'GET',
      headers: {
        Accept: 'application/json, text/plain, */*',
        ...headers
      },
      mode: 'cors'
    })
    const text = await res.text()
    previewMeta.value = `HTTP ${res.status} · 前端直请求`
    if (!res.ok) {
      jsonPreviewText.value = text
      ElMessage.error(`请求失败: HTTP ${res.status}`)
      return
    }
    try {
      jsonPreviewText.value = JSON.stringify(JSON.parse(text), null, 2)
    } catch {
      jsonPreviewText.value = text
    }
    return
  } catch {
    // CORS 或网络限制，走后端仅拉取 JSON 文本（不解析 HTML）
  }

  const res = await previewTarget({
    targetUrl: props.targetUrl,
    crawlRules: apiPayload.value,
    stepUrl: url !== props.targetUrl.trim() ? url : undefined
  })
  previewMeta.value = `HTTP ${res.httpStatus} · 经后端代理（仅 JSON）`
  jsonPreviewText.value = res.jsonPreview
    ? JSON.stringify(res.jsonPreview, null, 2)
    : res.bodyPreview ?? ''
  if (res.httpStatus >= 400) {
    ElMessage.error(`预览失败: HTTP ${res.httpStatus}`)
  }
}

async function loadPagePreview(url: string) {
  if (pageEmbedMode.value === 'direct') {
    iframeSrc.value = url
    previewMeta.value = '浏览器直链'
    if (hasHeaders.value) {
      ElMessage.info('直链不携带请求头，鉴权页请改用「代理嵌入」')
    }
    return
  }

  const stepIdx = model.value.mode === 'pipeline' ? Number(activeStep.value) : 0
  const stepUrl =
    model.value.mode === 'pipeline' && model.value.steps[stepIdx]?.url?.trim()
      ? model.value.steps[stepIdx].url.trim()
      : undefined

  const { embedId } = await createEmbedSession({
    targetUrl: props.targetUrl,
    crawlRules: apiPayload.value,
    stepUrl: stepUrl && stepUrl !== props.targetUrl.trim() ? stepUrl : undefined
  })
  iframeSrc.value = buildEmbedIframeSrc(embedId)
  iframeKey.value += 1
  previewMeta.value = '代理嵌入（静态只读）'
}

async function loadPreview() {
  if (!props.targetUrl?.trim()) {
    ElMessage.warning('请先填写原始地址')
    return
  }
  const url = previewPageUrl.value
  if (!url) {
    ElMessage.warning('地址无效')
    return
  }

  if (previewKind.value === 'page') {
    if (pageEmbedMode.value === 'direct' && (hasHeaders.value || suggestProxyEmbed(url))) {
      pageEmbedMode.value = 'proxy'
      ElMessage.info('当前地址建议使用「代理嵌入」，已自动切换')
    }
  }

  previewLoading.value = true
  previewVisible.value = true
  try {
    if (previewKind.value === 'json') {
      iframeSrc.value = ''
      jsonPreviewText.value = ''
      await loadJsonPreview(url)
    } else {
      jsonPreviewText.value = ''
      await loadPagePreview(url)
    }
  } catch (e: unknown) {
    ElMessage.error(e instanceof Error ? e.message : '预览加载失败')
  } finally {
    previewLoading.value = false
  }
}

watch(
  () => props.modelValue,
  (val) => {
    model.value = fromApiCrawlRules(val as Record<string, unknown>)
  },
  { immediate: true, deep: true }
)

watch(pageEmbedMode, () => {
  previewPicker.stopPick()
})

watch([() => props.targetUrl, previewPageUrl], () => {
  closePreview()
  jsonPreviewText.value = ''
})
</script>

<style scoped lang="scss">
.visual-rules {
  width: 100%;
}

.hint {
  margin-bottom: 12px;
}

.header-warn {
  margin-bottom: 12px;
}

.preview-toolbar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.preview-collapse {
  margin-bottom: 16px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  overflow: hidden;

  :deep(.el-collapse-item__header) {
    padding-left: 12px;
    font-weight: 600;
  }

  :deep(.el-collapse-item__content) {
    padding: 0 12px 12px;
  }
}

.collapse-title {
  margin-right: 8px;
}

.meta-tag {
  margin-right: 6px;
}

.rules-section {
  margin-top: 4px;
}

.panel-title {
  font-weight: 600;
  margin-bottom: 8px;
  font-size: 14px;
}

.preview-box {
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background: #fff;
  min-height: 320px;
  max-height: 480px;
  overflow: hidden;
}

.html-box {
  display: flex;
  flex-direction: column;
  height: 480px;
}

.preview-readonly-tip {
  flex-shrink: 0;
  padding: 6px 10px;
  font-size: 12px;
  color: #909399;
  background: #f4f4f5;
  border-bottom: 1px solid #ebeef5;
}

.html-box.is-picking {
  box-shadow: 0 0 0 2px #409eff inset;
}

.preview-iframe {
  flex: 1;
  width: 100%;
  min-height: 0;
  border: none;
  background: #fff;
}

.json-pre {
  margin: 0;
  padding: 12px;
  font-size: 12px;
  max-height: 480px;
  overflow: auto;
  white-space: pre-wrap;
  word-break: break-all;
}

.mode-switch {
  margin-bottom: 12px;
}

.step-tabs {
  margin-top: 4px;
}
</style>
