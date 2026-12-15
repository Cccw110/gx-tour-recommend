<template>
  <div class="front-layout">
    <AppHeader />
    <main class="front-main">
      <router-view v-slot="{ Component }">
        <transition name="fade-slide" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>
    <AppFooter />
  </div>
</template>

<script setup>
import AppHeader from '@/components/AppHeader.vue'
import AppFooter from '@/components/AppFooter.vue'
</script>

<style scoped>
.front-layout {
  display: flex;
  min-height: 100vh;
  flex-direction: column;
}

.front-main {
  flex: 1;
  padding-top: var(--gx-header-height);
}
</style>
