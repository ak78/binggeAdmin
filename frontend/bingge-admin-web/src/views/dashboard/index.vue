<template>
  <div class="dashboard">
    <el-card shadow="never">
      <template #header>
        <span>欢迎使用 binggeAdmin</span>
      </template>
      <p class="desc">个人后台管理平台 · P0 平台壳已就绪</p>
      <el-descriptions :column="1" border>
        <el-descriptions-item label="平台状态">
          <el-tag :type="platformOk ? 'success' : 'danger'">
            {{ platformHealth?.status ?? '检测中' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="爬虫模块">
          <el-tag :type="crawlerOk ? 'success' : 'info'">
            {{ crawlerHealth?.status ?? '检测中' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="服务时间">
          {{ platformHealth?.timestamp ?? '-' }}
        </el-descriptions-item>
      </el-descriptions>
      <el-button type="primary" class="refresh-btn" :loading="loading" @click="loadHealth">
        刷新状态
      </el-button>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import {
  fetchCrawlerModuleHealth,
  fetchPlatformHealth,
  type HealthData
} from '@/api/platform/health'

const loading = ref(false)
const platformHealth = ref<HealthData | null>(null)
const crawlerHealth = ref<{ module: string; status: string } | null>(null)
const platformOk = ref(false)
const crawlerOk = ref(false)

async function loadHealth() {
  loading.value = true
  try {
    const [p, c] = await Promise.all([fetchPlatformHealth(), fetchCrawlerModuleHealth()])
    platformHealth.value = p.data.data
    crawlerHealth.value = c.data.data
    platformOk.value = p.data.data?.status === 'UP'
    crawlerOk.value = c.data.data?.status === 'READY'
  } catch {
    platformOk.value = false
    crawlerOk.value = false
  } finally {
    loading.value = false
  }
}

onMounted(loadHealth)
</script>

<style scoped lang="scss">
.dashboard {
  padding: 8px;
}

.desc {
  color: #606266;
  margin-bottom: 16px;
}

.refresh-btn {
  margin-top: 16px;
}
</style>
