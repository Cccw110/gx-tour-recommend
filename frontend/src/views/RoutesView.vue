<template>
  <div class="gx-container routes-page">
    <!-- ============ 官方线路 ============ -->
    <section class="gx-section">
      <div class="gx-section-head">
        <div>
          <h1 class="gx-section-title">精选线路攻略</h1>
          <p class="gx-section-sub">官方精心规划的广西行程，跟着走就对了</p>
        </div>
        <el-button text type="primary" @click="$router.push('/explore')">
          先去逛逛景点<el-icon><ArrowRight /></el-icon>
        </el-button>
      </div>

      <div v-loading="officialLoading" class="route-grid">
        <article
          v-for="route in officialRoutes"
          :key="route.id"
          class="route-card gx-card"
          @click="goDetail(route)"
        >
          <div class="route-card__cover">
            <img :src="route.coverUrl" :alt="route.title" loading="lazy" />
            <span class="route-card__days">{{ dayBadge(route.days) }}</span>
          </div>
          <div class="route-card__body">
            <h3 class="route-card__title">{{ route.title }}</h3>
            <div class="route-card__tags">
              <span v-for="city in route.cityNames || []" :key="city" class="gx-tag">{{ city }}</span>
            </div>
            <p class="route-card__intro">{{ route.intro }}</p>
            <div class="route-card__foot">
              <span class="gx-muted"><el-icon :size="13"><LocationInformation /></el-icon>{{ route.spotCount }} 个景点</span>
              <span class="gx-muted"><el-icon :size="13"><User /></el-icon>{{ route.authorName || '官方' }}</span>
              <span class="gx-muted"><el-icon :size="13"><View /></el-icon>{{ route.views }}</span>
            </div>
          </div>
        </article>
        <el-empty v-if="!officialLoading && !officialRoutes.length" description="暂无官方线路" />
      </div>
    </section>

    <!-- ============ 我的线路 ============ -->
    <section v-if="userStore.isLoggedIn" class="gx-section">
      <div class="gx-section-head">
        <div>
          <h2 class="gx-section-title">我的线路</h2>
          <p class="gx-section-sub">你亲手编排的行程，随时查看与调整</p>
        </div>
        <el-button type="primary" round :icon="Plus" @click="$router.push('/plan')">去规划行程</el-button>
      </div>

      <div v-loading="mineLoading" class="route-grid">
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
              <span class="gx-muted"><el-icon :size="13"><View /></el-icon>{{ route.views }}</span>
              <span class="route-card__ops">
                <el-button size="small" text type="primary" :icon="View" @click.stop="goDetail(route)">查看</el-button>
                <el-button size="small" text type="primary" :icon="Edit" @click.stop="$router.push('/plan')">编辑</el-button>
                <el-button size="small" text type="danger" :icon="Delete" @click.stop="onDelete(route)">删除</el-button>
              </span>
            </div>
          </div>
        </article>
      </div>
      <el-empty v-if="!mineLoading && !myRoutes.length" description="你还没有自建线路">
        <el-button type="primary" round @click="$router.push('/plan')">去规划行程</el-button>
      </el-empty>
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight, Delete, Edit, LocationInformation, Plus, User, View } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteRoute, getMyRoutes, getOfficialRoutes } from '@/api'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const officialRoutes = ref([])
const officialLoading = ref(false)
const myRoutes = ref([])
const mineLoading = ref(false)

const dayBadge = (days) => (!days ? '' : Number(days) > 1 ? `${days}天${Number(days) - 1}晚` : '1日游')

const goDetail = (route) => router.push(`/route/${route.id}`)

const loadOfficial = async () => {
  officialLoading.value = true
  try {
    officialRoutes.value = (await getOfficialRoutes()) || []
  } finally {
    officialLoading.value = false
  }
}

const loadMine = async () => {
  if (!userStore.isLoggedIn) return
  mineLoading.value = true
  try {
    myRoutes.value = (await getMyRoutes()) || []
  } finally {
    mineLoading.value = false
  }
}

const onDelete = async (route) => {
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

onMounted(() => {
  loadOfficial()
  loadMine()
})
</script>

<style scoped>
.routes-page {
  padding-top: 32px;
  padding-bottom: 24px;
}

.routes-page .gx-section:first-child {
  margin-top: 0;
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
  cursor: pointer;
}

.route-card__cover {
  position: relative;
  aspect-ratio: 16 / 9;
  overflow: hidden;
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
  flex-wrap: wrap;
  gap: 14px;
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
  gap: 4px;
  margin-left: auto;
}

@media (max-width: 900px) {
  .route-grid {
    grid-template-columns: 1fr;
  }

  .routes-page {
    padding-top: 20px;
  }
}
</style>
