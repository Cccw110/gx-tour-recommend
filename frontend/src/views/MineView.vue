<template>
  <div class="gx-container mine-page">
    <div class="mine-head">
      <h1 class="gx-section-title">我的行程</h1>
      <p class="gx-section-sub">收藏的风景与自建线路，都收在这里</p>
    </div>

    <!-- 未登录 -->
    <el-empty v-if="!userStore.isLoggedIn" description="登录后即可查看收藏与自建线路">
      <el-button type="primary" round @click="goLogin">去登录</el-button>
    </el-empty>

    <el-tabs v-else v-model="activeTab" class="mine-tabs" @tab-change="onTabChange">
      <!-- ============ 我的收藏 ============ -->
      <el-tab-pane label="我的收藏" name="favorite">
        <div v-loading="favLoading" class="gx-grid">
          <SpotCard
            v-for="spot in favorites"
            :key="spot.id"
            :spot="spot"
            @favorite="onUnfavorite"
            @add-plan="onAddPlan"
          />
        </div>
        <el-empty v-if="!favLoading && !favorites.length" description="还没有收藏的景点">
          <el-button type="primary" round @click="$router.push('/explore')">去探索景点</el-button>
        </el-empty>
      </el-tab-pane>

      <!-- ============ 我的线路 ============ -->
      <el-tab-pane label="我的线路" name="route">
        <div v-loading="routeLoading" class="route-grid">
          <article v-for="route in myRoutes" :key="route.id" class="route-card gx-card">
            <div class="route-card__cover" @click="goDetail(route)">
              <img :src="route.coverUrl" :alt="route.title" loading="lazy" />
              <span class="route-card__days">{{ dayBadge(route.days) }}</span>
            </div>
            <div class="route-card__body">
              <h3 class="route-card__title" @click="goDetail(route)">{{ route.title }}</h3>
              <div class="route-card__tags">
                <span v-for="city in route.cityNames || []" :key="city" class="gx-tag">{{ city }}</span>
              </div>
              <p class="route-card__intro">{{ route.intro || '暂无简介' }}</p>
              <div class="route-card__foot">
                <span class="gx-muted"><el-icon :size="13"><LocationInformation /></el-icon>{{ route.spotCount }} 个景点</span>
                <span class="route-card__ops">
                  <el-button size="small" text type="primary" :icon="View" @click.stop="goDetail(route)">查看</el-button>
                  <el-button size="small" text type="primary" :icon="Edit" @click.stop="$router.push('/plan')">编辑</el-button>
                  <el-button size="small" text type="danger" :icon="Delete" @click.stop="onDeleteRoute(route)">删除</el-button>
                </span>
              </div>
            </div>
          </article>
        </div>
        <el-empty v-if="!routeLoading && !myRoutes.length" description="还没有自建线路">
          <el-button type="primary" round @click="$router.push('/plan')">去规划行程</el-button>
        </el-empty>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { Delete, Edit, LocationInformation, View } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import SpotCard from '@/components/SpotCard.vue'
import { deleteRoute, getFavorites, getMyRoutes, toggleFavorite } from '@/api'
import { useUserStore } from '@/stores/user'
import { usePlanStore } from '@/stores/plan'

const router = useRouter()
const userStore = useUserStore()
const planStore = usePlanStore()

const activeTab = ref('favorite')

const favorites = ref([])
const favLoading = ref(false)
const myRoutes = ref([])
const routeLoading = ref(false)

const dayBadge = (days) => (!days ? '' : Number(days) > 1 ? `${days}天${Number(days) - 1}晚` : '1日游')

const goLogin = () => router.push({ path: '/login', query: { redirect: '/mine' } })
const goDetail = (route) => router.push(`/route/${route.id}`)

const loadFavorites = async () => {
  favLoading.value = true
  try {
    favorites.value = (await getFavorites()) || []
  } finally {
    favLoading.value = false
  }
}

const loadRoutes = async () => {
  routeLoading.value = true
  try {
    myRoutes.value = (await getMyRoutes()) || []
  } finally {
    routeLoading.value = false
  }
}

const onUnfavorite = async (spot) => {
  await toggleFavorite(spot.id)
  favorites.value = favorites.value.filter((s) => s.id !== spot.id)
  ElMessage.success('已取消收藏')
}

const onAddPlan = (spot) => {
  const ok = planStore.add(spot)
  ElMessage[ok ? 'success' : 'info'](ok ? '已加入行程单' : '该景点已在行程单中')
}

const onDeleteRoute = async (route) => {
  try {
    await ElMessageBox.confirm(`确定删除线路「${route.title}」吗？删除后不可恢复。`, '删除确认', {
      type: 'warning',
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
    })
  } catch (e) {
    return
  }
  await deleteRoute(route.id)
  ElMessage.success('线路已删除')
  myRoutes.value = myRoutes.value.filter((r) => r.id !== route.id)
}

const onTabChange = (name) => {
  if (name === 'favorite' && !favorites.value.length) loadFavorites()
  if (name === 'route' && !myRoutes.value.length) loadRoutes()
}

if (userStore.isLoggedIn) {
  loadFavorites()
  loadRoutes()
}
</script>

<style scoped>
.mine-page {
  padding-top: 32px;
  padding-bottom: 24px;
}

.mine-head {
  margin-bottom: 10px;
}

.mine-head .gx-section-sub {
  margin-top: 6px;
}

.mine-tabs {
  margin-top: 8px;
}

.route-grid {
  display: grid;
  gap: 20px;
  grid-template-columns: repeat(3, 1fr);
}

.route-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.route-card__cover {
  position: relative;
  aspect-ratio: 16 / 9;
  overflow: hidden;
  cursor: pointer;
  background: var(--gx-primary-light);
}

.route-card__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.route-card:hover .route-card__cover img {
  transform: scale(1.05);
}

.route-card__days {
  position: absolute;
  left: 12px;
  bottom: 12px;
  padding: 4px 12px;
  border-radius: 999px;
  background: rgba(15, 123, 108, 0.92);
  color: #fff;
  font-size: 12px;
}

.route-card__body {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 10px;
  padding: 16px 18px 18px;
}

.route-card__title {
  margin: 0;
  font-size: 17px;
  font-weight: 700;
  cursor: pointer;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.route-card__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.route-card__intro {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--gx-text-muted);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.route-card__foot {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: auto;
  padding-top: 6px;
  font-size: 12.5px;
}

.route-card__foot .gx-muted {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.route-card__ops {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  margin-left: auto;
}

@media (max-width: 900px) {
  .mine-page {
    padding-top: 20px;
  }

  .route-grid {
    grid-template-columns: 1fr;
  }
}
</style>
