<template>
  <header class="app-header" :class="{ 'is-scrolled': scrolled }">
    <div class="gx-container header-inner">
      <router-link to="/" class="brand">
        <span class="brand-logo">
          <svg viewBox="0 0 32 32" width="30" height="30" aria-hidden="true">
            <path d="M3 22 L11 9 L17 19 L21 13 L29 22 Z" fill="currentColor" opacity="0.9" />
            <circle cx="23" cy="8" r="3.4" fill="#ff7a45" />
          </svg>
        </span>
        <span class="brand-text">
          <strong>广西风景导览</strong>
          <small>GUANGXI SCENIC GUIDE</small>
        </span>
      </router-link>

      <nav class="nav">
        <router-link v-for="item in navItems" :key="item.path" :to="item.path" class="nav-link">
          {{ item.label }}
        </router-link>
      </nav>

      <div class="header-actions">
        <div class="search-box">
          <el-icon><Search /></el-icon>
          <input
            v-model="keyword"
            type="text"
            placeholder="搜索景点 / 目的地"
            @keyup.enter="doSearch"
          />
        </div>

        <router-link to="/plan" class="plan-entry" title="我的行程单">
          <el-badge :value="planStore.count" :hidden="planStore.count === 0" :offset="[-2, 4]">
            <el-icon :size="20"><Tickets /></el-icon>
          </el-badge>
        </router-link>

        <template v-if="userStore.isLoggedIn">
          <el-dropdown trigger="click" @command="onCommand">
            <span class="user-entry">
              <el-avatar :size="30" :src="userStore.user?.avatar">
                {{ userStore.nickname.slice(0, 1) }}
              </el-avatar>
              <span class="user-name">{{ userStore.nickname }}</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="mine" :icon="Tickets">我的行程</el-dropdown-item>
                <el-dropdown-item v-if="userStore.isAdmin" command="admin" :icon="Setting">
                  后台管理
                </el-dropdown-item>
                <el-dropdown-item command="logout" divided :icon="SwitchButton">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
        <el-button v-else type="primary" round @click="$router.push('/login')">登录 / 注册</el-button>
      </div>
    </div>
  </header>
</template>

<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Search, SwitchButton, Tickets, Setting } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { usePlanStore } from '@/stores/plan'

const router = useRouter()
const userStore = useUserStore()
const planStore = usePlanStore()

const keyword = ref('')
const scrolled = ref(false)

const navItems = [
  { label: '首页', path: '/' },
  { label: '探索景点', path: '/explore' },
  { label: '线路攻略', path: '/routes' },
  { label: '我的行程', path: '/mine' },
]

const doSearch = () => {
  router.push({ path: '/explore', query: keyword.value ? { kw: keyword.value } : {} })
}

const onCommand = (command) => {
  if (command === 'logout') {
    userStore.logout()
    ElMessage.success('已退出登录')
    router.push('/')
  } else if (command === 'mine') {
    router.push('/mine')
  } else if (command === 'admin') {
    router.push('/admin')
  }
}

const onScroll = () => {
  scrolled.value = window.scrollY > 20
}

onMounted(() => {
  window.addEventListener('scroll', onScroll, { passive: true })
  onScroll()
})

onUnmounted(() => window.removeEventListener('scroll', onScroll))
</script>

<style scoped>
.app-header {
  position: fixed;
  z-index: 100;
  top: 0;
  left: 0;
  right: 0;
  height: var(--gx-header-height);
  background: rgba(255, 255, 255, 0.86);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid transparent;
  transition: box-shadow 0.25s ease, border-color 0.25s ease;
}

.app-header.is-scrolled {
  border-color: var(--gx-border);
  box-shadow: var(--gx-shadow-sm);
}

.header-inner {
  display: flex;
  height: 100%;
  align-items: center;
  gap: 26px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.brand-logo {
  display: grid;
  width: 40px;
  height: 40px;
  place-items: center;
  border-radius: 12px;
  background: var(--gx-primary-light);
  color: var(--gx-primary);
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}

.brand-text strong {
  font-size: 17px;
  letter-spacing: 1px;
}

.brand-text small {
  font-size: 10px;
  color: var(--gx-text-muted);
  letter-spacing: 1.4px;
}

.nav {
  display: flex;
  align-items: center;
  gap: 4px;
}

.nav-link {
  padding: 8px 14px;
  border-radius: 10px;
  color: var(--gx-text-sub);
  font-size: 15px;
  transition: background 0.2s ease, color 0.2s ease;
}

.nav-link:hover {
  color: var(--gx-primary);
  background: var(--gx-primary-light);
}

.nav-link.router-link-exact-active {
  color: var(--gx-primary-dark);
  background: var(--gx-primary-light);
  font-weight: 600;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-left: auto;
}

.search-box {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 38px;
  padding: 0 14px;
  border-radius: 999px;
  background: var(--gx-bg);
  border: 1px solid var(--gx-border);
  color: var(--gx-text-muted);
  transition: border-color 0.2s ease, background 0.2s ease;
}

.search-box:focus-within {
  border-color: var(--gx-primary);
  background: #fff;
}

.search-box input {
  width: 178px;
  border: none;
  outline: none;
  background: transparent;
  font-size: 14px;
  color: var(--gx-text);
}

.plan-entry {
  display: grid;
  width: 38px;
  height: 38px;
  place-items: center;
  border-radius: 50%;
  color: var(--gx-text-sub);
  transition: background 0.2s ease, color 0.2s ease;
}

.plan-entry:hover {
  background: var(--gx-primary-light);
  color: var(--gx-primary);
}

.user-entry {
  display: flex;
  cursor: pointer;
  align-items: center;
  gap: 8px;
  padding: 4px 10px 4px 4px;
  border-radius: 999px;
  transition: background 0.2s ease;
}

.user-entry:hover {
  background: var(--gx-primary-light);
}

.user-name {
  font-size: 14px;
  max-width: 90px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

@media (max-width: 1080px) {
  .search-box input {
    width: 120px;
  }

  .nav-link {
    padding: 8px 10px;
    font-size: 14px;
  }
}

@media (max-width: 860px) {
  .nav,
  .search-box,
  .user-name {
    display: none;
  }
}
</style>
