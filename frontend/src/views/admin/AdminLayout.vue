<template>
  <div class="admin-layout">
    <aside class="admin-side" :class="{ 'is-collapsed': collapsed }">
      <div class="admin-brand">
        <el-icon :size="22"><Guide /></el-icon>
        <span v-show="!collapsed" class="admin-brand__text">广西风景导览 · 管理后台</span>
      </div>

      <el-menu
        class="admin-menu"
        :default-active="activePath"
        :collapse="collapsed"
        :collapse-transition="false"
        router
        background-color="#10312c"
        text-color="rgba(255, 255, 255, 0.72)"
        active-text-color="#ffffff"
      >
        <el-menu-item index="/admin/dashboard">
          <el-icon><DataLine /></el-icon>
          <template #title>数据概览</template>
        </el-menu-item>
        <el-menu-item index="/admin/spots">
          <el-icon><Place /></el-icon>
          <template #title>景点管理</template>
        </el-menu-item>
        <el-menu-item index="/admin/routes">
          <el-icon><Guide /></el-icon>
          <template #title>线路管理</template>
        </el-menu-item>
        <el-menu-item index="/admin/comments">
          <el-icon><ChatDotRound /></el-icon>
          <template #title>评论管理</template>
        </el-menu-item>
        <el-menu-item index="/admin/users">
          <el-icon><User /></el-icon>
          <template #title>用户管理</template>
        </el-menu-item>
      </el-menu>

      <div class="admin-side__foot">
        <router-link to="/" class="admin-back" :title="collapsed ? '返回前台' : ''">
          <el-icon><Back /></el-icon>
          <span v-show="!collapsed">返回前台</span>
        </router-link>
      </div>
    </aside>

    <section class="admin-main">
      <router-view />
    </section>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { Back, ChatDotRound, DataLine, Guide, Place, User } from '@element-plus/icons-vue'

const route = useRoute()
const collapsed = ref(false)

const activePath = computed(() => route.path)

const syncCollapse = () => {
  collapsed.value = window.innerWidth < 900
}

onMounted(() => {
  syncCollapse()
  window.addEventListener('resize', syncCollapse)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', syncCollapse)
})
</script>

<style scoped>
.admin-layout {
  display: flex;
  min-height: 100vh;
  background: var(--gx-bg);
}

.admin-side {
  position: sticky;
  top: 0;
  display: flex;
  flex: 0 0 210px;
  flex-direction: column;
  width: 210px;
  height: 100vh;
  background: #10312c;
  transition: width 0.25s ease, flex-basis 0.25s ease;
}

.admin-side.is-collapsed {
  flex-basis: 64px;
  width: 64px;
}

.admin-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 68px;
  padding: 0 18px;
  color: #fff;
  font-size: 15px;
  font-weight: 700;
  white-space: nowrap;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.admin-brand__text {
  overflow: hidden;
  text-overflow: ellipsis;
}

.admin-menu {
  flex: 1;
  overflow-x: hidden;
  overflow-y: auto;
  border-right: none;
}

.admin-menu :deep(.el-menu-item) {
  height: 48px;
  margin: 4px 10px;
  border-radius: var(--gx-radius-sm);
}

.admin-menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.08);
}

.admin-menu :deep(.el-menu-item.is-active) {
  background: var(--gx-primary);
  color: #fff;
}

.admin-side.is-collapsed .admin-menu :deep(.el-menu-item) {
  margin: 4px 8px;
  padding: 0 18px;
}

.admin-side__foot {
  padding: 14px 18px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.admin-back {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: rgba(255, 255, 255, 0.7);
  font-size: 14px;
  white-space: nowrap;
  transition: color 0.2s ease;
}

.admin-back:hover {
  color: #fff;
}

.admin-main {
  flex: 1;
  min-width: 0;
  height: 100vh;
  padding: 22px 20px;
  overflow-y: auto;
}
</style>
