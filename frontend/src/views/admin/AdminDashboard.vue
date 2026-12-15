<template>
  <div class="admin-page">
    <header class="admin-page__head">
      <h1 class="admin-page__title">数据概览</h1>
      <p class="admin-page__sub">广西风景导览系统运营数据一览</p>
    </header>

    <div v-loading="loading" class="stat-grid">
      <div v-for="card in statCards" :key="card.key" class="stat-card">
        <span class="stat-card__icon">
          <el-icon :size="22"><component :is="card.icon" /></el-icon>
        </span>
        <div class="stat-card__body">
          <div class="stat-card__value">{{ formatNumber(card.value) }}</div>
          <div class="stat-card__label">{{ card.label }}</div>
        </div>
      </div>
    </div>

    <section class="panel">
      <div class="panel__head">
        <h2 class="panel__title">景点热度排行</h2>
        <span class="panel__sub">按浏览量 Top 10</span>
      </div>
      <el-table v-loading="rankLoading" :data="rank" stripe style="width: 100%">
        <el-table-column label="排名" width="72" align="center">
          <template #default="{ $index }">
            <span class="rank-no" :class="{ 'is-top': $index < 3 }">{{ $index + 1 }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="景点名" min-width="160" show-overflow-tooltip />
        <el-table-column prop="cityName" label="所属城市" width="120" />
        <el-table-column prop="views" label="浏览量" width="120" sortable />
        <el-table-column prop="favoriteCount" label="收藏量" width="120" sortable />
      </el-table>
    </section>

    <section class="panel">
      <div class="panel__head">
        <h2 class="panel__title">各地市景点分布</h2>
        <span class="panel__sub">按上架景点数量</span>
      </div>
      <div v-if="cityBars.length" class="city-chart">
        <div v-for="item in cityBars" :key="item.name" class="city-bar">
          <span class="city-bar__name">{{ item.name }}</span>
          <div class="city-bar__track">
            <div class="city-bar__fill" :style="{ width: item.percent }"></div>
          </div>
          <span class="city-bar__value">{{ item.value }}</span>
        </div>
      </div>
      <p v-else class="panel__empty">暂无数据</p>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ChatDotRound, CircleCheck, MapLocation, Place, User, View } from '@element-plus/icons-vue'
import { adminOverview, adminRank } from '@/api'

const loading = ref(false)
const rankLoading = ref(false)
const overview = ref({})
const rank = ref([])

const statCards = computed(() => [
  { key: 'spotCount', label: '景点总数', value: overview.value.spotCount || 0, icon: Place },
  { key: 'onlineSpotCount', label: '已上架景点', value: overview.value.onlineSpotCount || 0, icon: CircleCheck },
  { key: 'userCount', label: '注册用户', value: overview.value.userCount || 0, icon: User },
  { key: 'routeCount', label: '推荐线路', value: overview.value.routeCount || 0, icon: MapLocation },
  { key: 'commentCount', label: '评论总数', value: overview.value.commentCount || 0, icon: ChatDotRound },
  { key: 'totalViews', label: '总浏览量', value: overview.value.totalViews || 0, icon: View },
])

const cityBars = computed(() => {
  const list = overview.value.cityDistribution || []
  const max = Math.max(...list.map((i) => Number(i.value) || 0), 1)
  return list.map((i) => ({
    name: i.name,
    value: i.value || 0,
    percent: `${Math.max((Number(i.value) || 0) / max * 100, 2)}%`,
  }))
})

const formatNumber = (n) => Number(n || 0).toLocaleString('zh-CN')

const loadOverview = async () => {
  loading.value = true
  try {
    overview.value = (await adminOverview()) || {}
  } catch (e) {
    overview.value = {}
  } finally {
    loading.value = false
  }
}

const loadRank = async () => {
  rankLoading.value = true
  try {
    rank.value = (await adminRank({ type: 'views', limit: 10 })) || []
  } catch (e) {
    rank.value = []
  } finally {
    rankLoading.value = false
  }
}

onMounted(() => {
  loadOverview()
  loadRank()
})
</script>

<style scoped>
.admin-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.admin-page__head {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.admin-page__title {
  margin: 0;
  font-size: 22px;
  font-weight: 700;
}

.admin-page__sub {
  margin: 0;
  color: var(--gx-text-sub);
  font-size: 13px;
}

.stat-grid {
  display: grid;
  gap: 16px;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px;
  background: var(--gx-surface);
  border: 1px solid var(--gx-border);
  border-radius: var(--gx-radius);
  box-shadow: var(--gx-shadow-sm);
}

.stat-card__icon {
  display: grid;
  width: 46px;
  height: 46px;
  place-items: center;
  border-radius: 12px;
  background: var(--gx-primary-light);
  color: var(--gx-primary);
}

.stat-card__value {
  font-size: 26px;
  font-weight: 800;
  line-height: 1.2;
  color: var(--gx-text);
}

.stat-card__label {
  margin-top: 2px;
  color: var(--gx-text-sub);
  font-size: 13px;
}

.panel {
  padding: 18px 20px;
  background: var(--gx-surface);
  border: 1px solid var(--gx-border);
  border-radius: var(--gx-radius);
  box-shadow: var(--gx-shadow-sm);
}

.panel__head {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin-bottom: 14px;
}

.panel__title {
  position: relative;
  margin: 0;
  padding-left: 12px;
  font-size: 17px;
  font-weight: 700;
}

.panel__title::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 4px;
  height: 16px;
  border-radius: 3px;
  background: linear-gradient(180deg, var(--gx-primary), var(--gx-accent));
}

.panel__sub {
  color: var(--gx-text-muted);
  font-size: 12px;
}

.panel__empty {
  margin: 0;
  padding: 24px 0;
  color: var(--gx-text-muted);
  text-align: center;
}

.rank-no {
  display: inline-grid;
  width: 24px;
  height: 24px;
  place-items: center;
  border-radius: 50%;
  background: var(--gx-bg);
  color: var(--gx-text-sub);
  font-size: 12px;
  font-weight: 700;
}

.rank-no.is-top {
  background: var(--gx-accent);
  color: #fff;
}

.city-chart {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.city-bar {
  display: grid;
  align-items: center;
  gap: 12px;
  grid-template-columns: 84px 1fr 48px;
}

.city-bar__name {
  overflow: hidden;
  color: var(--gx-text-sub);
  font-size: 13px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.city-bar__track {
  height: 14px;
  overflow: hidden;
  border-radius: 999px;
  background: var(--gx-bg);
}

.city-bar__fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, var(--gx-primary), var(--gx-accent));
  transition: width 0.5s ease;
}

.city-bar__value {
  color: var(--gx-text);
  font-size: 13px;
  font-weight: 600;
  text-align: right;
}
</style>
