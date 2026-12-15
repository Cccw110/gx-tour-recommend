<template>
  <div class="route-detail">
    <div v-loading="loading" class="route-detail__wrap">
      <template v-if="currentRoute">
        <!-- ============ Banner ============ -->
        <section class="banner">
          <div class="banner__bg" :style="{ backgroundImage: `url(${currentRoute.coverUrl})` }" />
          <div class="banner__mask" />
          <div class="gx-container banner__inner">
            <div class="banner__main">
              <p class="banner__eyebrow">{{ currentRoute.isOfficial ? '官方精选线路' : '我的自建线路' }}</p>
              <h1 class="banner__title">{{ currentRoute.title }}</h1>
              <div class="banner__meta">
                <span><el-icon><Calendar /></el-icon>{{ dayBadge }}</span>
                <span><el-icon><LocationInformation /></el-icon>{{ (currentRoute.cityNames || []).join(' · ') || '广西' }}</span>
                <span><el-icon><Flag /></el-icon>{{ currentRoute.spotCount }} 个景点</span>
                <span><el-icon><View /></el-icon>{{ currentRoute.views }} 次浏览</span>
                <span><el-icon><User /></el-icon>{{ currentRoute.authorName || '官方' }}</span>
              </div>
              <p v-if="currentRoute.intro" class="banner__intro">{{ currentRoute.intro }}</p>
            </div>

            <div class="banner__actions">
              <el-button round :icon="Share" @click="shareRoute">分享行程</el-button>
              <el-button round type="primary" :icon="Printer" @click="printRoute">打印 / 导出行程单</el-button>
            </div>
          </div>
        </section>

        <!-- ============ 行程时间线 ============ -->
        <div class="gx-container route-detail__body">
          <section v-for="day in dayPlans" :key="day.dayIndex" class="day-block">
            <div class="day-block__head">
              <span class="day-block__badge">Day {{ day.dayIndex }}</span>
              <span class="gx-muted">共 {{ day.items.length }} 个行程点</span>
            </div>

            <el-timeline class="day-block__timeline">
              <el-timeline-item
                v-for="(item, index) in day.items"
                :key="item.id || `${item.spotId}-${index}`"
                type="primary"
                :hollow="index !== 0"
                :timestamp="item.cityName"
              >
                <article class="stop" @click="goSpot(item)">
                  <span class="stop__index">{{ index + 1 }}</span>
                  <img class="stop__cover" :src="item.spotCover" :alt="item.spotName" loading="lazy" />
                  <div class="stop__info">
                    <div class="stop__title">
                      <strong>{{ item.spotName }}</strong>
                      <span v-if="item.spotLevel" class="gx-tag">{{ item.spotLevel }}</span>
                    </div>
                    <div class="stop__sub"><el-icon :size="13"><LocationInformation /></el-icon>{{ item.cityName }}</div>
                    <p v-if="item.note" class="stop__note">{{ item.note }}</p>
                  </div>
                  <el-icon class="stop__arrow"><ArrowRight /></el-icon>
                </article>
              </el-timeline-item>
            </el-timeline>
          </section>

          <el-empty v-if="!dayPlans.length" description="该线路暂无行程点" />
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowRight,
  Calendar,
  Flag,
  LocationInformation,
  Printer,
  Share,
  User,
  View,
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getRouteDetail } from '@/api'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const detail = ref(null)

/** 兼容后端返回 route / routeInfo 命名的差异 */
const currentRoute = computed(() => detail.value?.route || detail.value?.routeInfo || null)
const routeId = computed(() => route.params.id)

const dayBadge = computed(() => {
  const days = currentRoute.value?.days
  if (!days) return ''
  return Number(days) > 1 ? `${days}天${Number(days) - 1}晚` : '1日游'
})

/** 优先用 dayPlans，缺失时按 items 的 dayIndex 分组兜底 */
const dayPlans = computed(() => {
  const data = detail.value
  if (!data) return []
  let groups = data.dayPlans
  if (!groups || !groups.length) {
    const map = new Map()
    for (const item of data.items || []) {
      const day = item.dayIndex || 1
      if (!map.has(day)) map.set(day, [])
      map.get(day).push(item)
    }
    groups = [...map.entries()].map(([dayIndex, items]) => ({ dayIndex, items }))
  }
  return groups
    .map((g) => ({
      dayIndex: g.dayIndex,
      items: [...(g.items || [])].sort((a, b) => (a.sort ?? 0) - (b.sort ?? 0)),
    }))
    .sort((a, b) => a.dayIndex - b.dayIndex)
})

const goSpot = (item) => router.push(`/spot/${item.spotId}`)

const shareRoute = async () => {
  try {
    await navigator.clipboard.writeText(window.location.href)
    ElMessage.success('链接已复制')
  } catch (e) {
    ElMessage.info('复制失败，请手动复制地址栏链接')
  }
}

const printRoute = () => window.print()

onMounted(async () => {
  loading.value = true
  try {
    detail.value = await getRouteDetail(routeId.value)
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.route-detail__wrap {
  min-height: 60vh;
}

/* ---------------- Banner ---------------- */
.banner {
  position: relative;
  overflow: hidden;
  padding: 56px 0 40px;
}

.banner__bg {
  position: absolute;
  inset: 0;
  background-size: cover;
  background-position: center;
  transform: scale(1.03);
}

.banner__mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(105deg, rgba(6, 48, 43, 0.94) 0%, rgba(10, 74, 66, 0.82) 48%, rgba(10, 74, 66, 0.46) 100%);
}

.banner__inner {
  position: relative;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  color: #fff;
}

.banner__eyebrow {
  margin: 0 0 10px;
  font-size: 12px;
  letter-spacing: 2px;
  color: var(--gx-accent);
  font-weight: 600;
}

.banner__title {
  margin: 0 0 14px;
  font-size: 36px;
  line-height: 1.3;
  text-shadow: 0 4px 20px rgba(0, 0, 0, 0.3);
}

.banner__meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 20px;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.9);
}

.banner__meta span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.banner__intro {
  max-width: 700px;
  margin: 16px 0 0;
  font-size: 14px;
  line-height: 1.9;
  color: rgba(255, 255, 255, 0.8);
}

.banner__actions {
  display: flex;
  flex-shrink: 0;
  gap: 12px;
  padding-bottom: 4px;
}

/* ---------------- 时间线 ---------------- */
.route-detail__body {
  padding-top: 36px;
  padding-bottom: 30px;
}

.day-block {
  margin-bottom: 32px;
}

.day-block__head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
}

.day-block__badge {
  padding: 5px 16px;
  border-radius: 999px;
  background: linear-gradient(120deg, var(--gx-primary), var(--gx-primary-dark));
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.5px;
  box-shadow: var(--gx-shadow-sm);
}

.day-block__timeline {
  padding-left: 6px;
}

.stop {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px;
  border: 1px solid var(--gx-border);
  border-radius: var(--gx-radius);
  background: var(--gx-surface);
  box-shadow: var(--gx-shadow-sm);
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.stop:hover {
  transform: translateX(4px);
  box-shadow: var(--gx-shadow);
}

.stop__index {
  display: grid;
  width: 28px;
  height: 28px;
  flex-shrink: 0;
  place-items: center;
  border-radius: 50%;
  background: var(--gx-primary-light);
  color: var(--gx-primary-dark);
  font-size: 13px;
  font-weight: 700;
}

.stop__cover {
  width: 90px;
  height: 66px;
  flex-shrink: 0;
  border-radius: var(--gx-radius-sm);
  object-fit: cover;
}

.stop__info {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 5px;
  min-width: 0;
}

.stop__title {
  display: flex;
  align-items: center;
  gap: 8px;
}

.stop__title strong {
  font-size: 16px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.stop__sub {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12.5px;
  color: var(--gx-text-sub);
}

.stop__note {
  margin: 0;
  font-size: 12.5px;
  line-height: 1.6;
  color: var(--gx-text-muted);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.stop__arrow {
  flex-shrink: 0;
  color: var(--gx-text-muted);
}

/* ---------------- 响应式 ---------------- */
@media (max-width: 900px) {
  .banner {
    padding: 36px 0 28px;
  }

  .banner__title {
    font-size: 26px;
  }

  .banner__inner {
    flex-direction: column;
    align-items: flex-start;
  }

  .banner__actions {
    width: 100%;
  }

  .stop__cover {
    width: 70px;
    height: 54px;
  }
}

/* ---------------- 打印 ---------------- */
@media print {
  :global(.app-header),
  :global(.app-footer),
  .banner__actions {
    display: none !important;
  }

  .banner {
    padding: 0 0 16px;
  }

  .banner__mask {
    background: none;
  }

  .banner__inner {
    color: var(--gx-text);
  }

  .banner__title {
    color: var(--gx-text);
    text-shadow: none;
  }

  .banner__meta,
  .banner__intro {
    color: var(--gx-text-sub);
  }

  .stop {
    break-inside: avoid;
    box-shadow: none;
  }

  .route-detail__body {
    padding-top: 16px;
  }
}
</style>
