<template>
  <el-scrollbar>
    <el-menu
      :default-active="activeMenu"
      :collapse="collapse"
      background-color="#304156"
      text-color="#bfcbd9"
      active-text-color="#409eff"
      router
      :collapse-transition="false"
    >
      <template v-for="route in menuRoutes" :key="route.path">
        <el-sub-menu
          v-if="visibleChildren(route).length > 1"
          :index="route.path"
        >
          <template #title>
            <el-icon v-if="route.meta?.icon">
              <component :is="route.meta.icon" />
            </el-icon>
            <span>{{ route.meta?.title }}</span>
          </template>
          <el-menu-item
            v-for="child in visibleChildren(route)"
            :key="child.path"
            :index="resolvePath(route.path, child.path!)"
          >
            {{ child.meta?.title }}
          </el-menu-item>
        </el-sub-menu>
        <el-menu-item
          v-else-if="visibleChildren(route).length === 1"
          :index="resolvePath(route.path, visibleChildren(route)[0].path!)"
        >
          <el-icon v-if="visibleChildren(route)[0].meta?.icon || route.meta?.icon">
            <component :is="visibleChildren(route)[0].meta?.icon || route.meta?.icon" />
          </el-icon>
          <template #title>
            {{ visibleChildren(route)[0].meta?.title || route.meta?.title }}
          </template>
        </el-menu-item>
      </template>
    </el-menu>
  </el-scrollbar>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, type RouteRecordRaw } from 'vue-router'
import { constantRoutes } from '@/router'

defineProps<{ collapse: boolean }>()

const route = useRoute()

const menuRoutes = computed(() =>
  constantRoutes.filter(
    (r) =>
      !r.meta?.hidden &&
      (r.meta?.title || r.children?.some((c) => c.meta?.title && !c.meta?.hidden))
  )
)

const activeMenu = computed(() => route.path)

function visibleChildren(route: RouteRecordRaw) {
  return (route.children ?? []).filter((c) => !c.meta?.hidden && c.meta?.title)
}

function resolvePath(base: string, child: string) {
  if (child.startsWith('/')) return child
  return `${base}/${child}`.replace(/\/+/g, '/')
}
</script>
