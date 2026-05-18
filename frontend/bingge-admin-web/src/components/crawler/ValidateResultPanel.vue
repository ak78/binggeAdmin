<template>
  <el-card v-if="result" shadow="never" class="validate-panel">
    <template #header>
      <div class="panel-header">
        <span>预爬虫验证结果</span>
        <el-tag :type="result.passed ? 'success' : 'danger'">
          {{ result.passed ? '通过' : '未通过' }}
        </el-tag>
      </div>
    </template>

    <el-row v-if="result.errors.length" :gutter="12" class="section">
      <el-col :span="24">
        <div class="section-title error">错误</div>
        <ul class="msg-list error">
          <li v-for="(e, i) in result.errors" :key="'e' + i">{{ e }}</li>
        </ul>
      </el-col>
    </el-row>

    <el-row v-if="result.warnings.length" :gutter="12" class="section">
      <el-col :span="24">
        <div class="section-title warn">提示</div>
        <ul class="msg-list warn">
          <li v-for="(w, i) in result.warnings" :key="'w' + i">{{ w }}</li>
        </ul>
      </el-col>
    </el-row>

    <template v-if="result.detail">
      <el-descriptions :column="2" border class="section" title="检查明细">
        <el-descriptions-item label="robots.txt">
          <el-tag :type="result.detail.robots?.blocked ? 'danger' : 'success'" size="small">
            {{ result.detail.robots?.blocked ? '禁止爬取' : '未拦截' }}
          </el-tag>
          <span class="desc-text">{{ result.detail.robots?.message }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="目标可达性">
          <el-tag :type="result.detail.reachability?.reachable ? 'success' : 'danger'" size="small">
            {{ result.detail.reachability?.reachable ? '可达' : '不可达' }}
          </el-tag>
          <span class="desc-text">{{ result.detail.reachability?.message }}</span>
        </el-descriptions-item>
      </el-descriptions>

      <div v-if="result.detail.probe" class="section">
        <div class="section-title">规则试跑</div>
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="试跑状态">
            <el-tag :type="result.detail.probe.success ? 'success' : 'warning'" size="small">
              {{ result.detail.probe.success ? '成功' : '未完成' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="HTTP 状态">
            {{ result.detail.probe.httpStatus ?? '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="内容类型">
            {{ result.detail.probe.contentType ?? '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="页面标题">
            {{ result.detail.probe.title ?? '-' }}
          </el-descriptions-item>
          <el-descriptions-item v-if="result.detail.probe.pipelineStepCount" label="多页流程" :span="2">
            共 {{ result.detail.probe.pipelineStepCount }} 步（试跑验证入口页）
          </el-descriptions-item>
          <el-descriptions-item label="说明" :span="2">
            {{ result.detail.probe.message }}
          </el-descriptions-item>
        </el-descriptions>

        <div v-if="extractedEntries.length" class="extracted-block">
          <div class="section-title">字段提取预览</div>
          <el-table :data="extractedEntries" border size="small" stripe>
            <el-table-column prop="field" label="字段名" width="140" />
            <el-table-column label="匹配样例">
              <template #default="{ row }">
                <div v-for="(s, i) in row.samples" :key="i" class="sample-line">{{ s }}</div>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <el-collapse v-if="result.detail.probe.bodySnippet" class="snippet-collapse">
          <el-collapse-item title="响应内容片段" name="snippet">
            <pre class="snippet-pre">{{ result.detail.probe.bodySnippet }}</pre>
          </el-collapse-item>
        </el-collapse>
      </div>
    </template>
  </el-card>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { ValidateResponse } from '@/api/modules/crawler/task'

const props = defineProps<{
  result: ValidateResponse | null
}>()

const extractedEntries = computed(() => {
  const fields = props.result?.detail?.probe?.extractedFields
  if (!fields) return []
  return Object.entries(fields).map(([field, samples]) => ({
    field,
    samples: samples ?? []
  }))
})
</script>

<style scoped lang="scss">
.validate-panel {
  margin-bottom: 16px;
}

.panel-header {
  display: flex;
  align-items: center;
  gap: 12px;
}

.section {
  margin-bottom: 16px;
}

.section-title {
  font-weight: 600;
  margin-bottom: 8px;
  font-size: 14px;

  &.error {
    color: #f56c6c;
  }

  &.warn {
    color: #e6a23c;
  }
}

.msg-list {
  margin: 0;
  padding-left: 18px;
  font-size: 13px;

  &.error {
    color: #f56c6c;
  }

  &.warn {
    color: #909399;
  }
}

.desc-text {
  margin-left: 8px;
  font-size: 13px;
  color: #606266;
}

.extracted-block {
  margin-top: 12px;
}

.sample-line {
  font-size: 12px;
  line-height: 1.6;
  word-break: break-all;
  padding: 2px 0;
  border-bottom: 1px dashed #ebeef5;

  &:last-child {
    border-bottom: none;
  }
}

.snippet-collapse {
  margin-top: 12px;
}

.snippet-pre {
  max-height: 240px;
  overflow: auto;
  font-size: 12px;
  background: #f5f7fa;
  padding: 12px;
  border-radius: 4px;
  white-space: pre-wrap;
  word-break: break-all;
}
</style>
