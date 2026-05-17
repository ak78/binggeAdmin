<template>
  <el-container class="app-wrapper">
    <el-aside :width="isCollapse ? '64px' : '220px'" class="sidebar-container">
      <div class="logo">
        <span v-if="!isCollapse">binggeAdmin</span>
        <span v-else>BA</span>
      </div>
      <Sidebar :collapse="isCollapse" />
    </el-aside>
    <el-container>
      <el-header class="navbar-container">
        <Navbar :collapse="isCollapse" @toggle="isCollapse = !isCollapse" />
      </el-header>
      <el-main class="app-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import Sidebar from './components/Sidebar.vue'
import Navbar from './components/Navbar.vue'

const isCollapse = ref(false)
</script>

<style scoped lang="scss">
.app-wrapper {
  height: 100vh;
}

.sidebar-container {
  background-color: #304156;
  transition: width 0.2s;
  overflow: hidden;
}

.logo {
  height: 50px;
  line-height: 50px;
  text-align: center;
  color: #fff;
  font-weight: 600;
  font-size: 16px;
  background-color: #2b3a4d;
}

.navbar-container {
  padding: 0;
  height: 50px;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
}

.app-main {
  background: #f0f2f5;
  min-height: calc(100vh - 50px);
}
</style>
