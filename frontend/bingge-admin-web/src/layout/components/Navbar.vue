<template>
  <div class="navbar">
    <el-icon class="hamburger" @click="$emit('toggle')">
      <Expand v-if="collapse" />
      <Fold v-else />
    </el-icon>
    <span class="title">{{ appTitle }}</span>
  </div>
</template>

<script setup lang="ts">
import { Expand, Fold } from '@element-plus/icons-vue'

defineProps<{ collapse: boolean }>()
defineEmits<{ toggle: [] }>()

const appTitle = import.meta.env.VITE_APP_TITLE || 'binggeAdmin'
</script>

<style scoped lang="scss">
.navbar {
  display: flex;
  align-items: center;
  height: 50px;
  padding: 0 16px;
}

.hamburger {
  font-size: 20px;
  cursor: pointer;
  margin-right: 12px;
}

.title {
  font-size: 16px;
  font-weight: 500;
}
</style>
